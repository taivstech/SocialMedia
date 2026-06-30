package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.MessageService;
import com.taivs.socialmedia.dtos.request.MessageRequest;
import com.taivs.socialmedia.dtos.request.SharePostToUserRequest;
import com.taivs.socialmedia.dtos.response.MessageResponse;
import com.taivs.socialmedia.dtos.response.ConversationResponse;
import com.taivs.socialmedia.models.Conversation;
import com.taivs.socialmedia.models.ConversationParticipant;
import com.taivs.socialmedia.models.Message;
import com.taivs.socialmedia.models.Post;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.enums.ConversationType;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.ConversationParticipantRepository;
import com.taivs.socialmedia.repositories.ConversationRepository;
import com.taivs.socialmedia.repositories.MessageRepository;
import com.taivs.socialmedia.repositories.PostRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import com.taivs.socialmedia.utils.ConversationHashUtil;
import com.taivs.socialmedia.utils.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Slf4j
public class MessageServiceImpl implements MessageService {

    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository participantRepository;
    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final DateTimeFormatter dateTimeFormatter;
    private final SimpMessagingTemplate messagingTemplate;
    private final com.taivs.socialmedia.repositories.MessageReadRepository messageReadRepository;

    public List<MessageResponse> getMessages(UUID conversationId) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        log.info("Getting messages for conversation: {} by user: {}", conversationId, userId);

        // Check if conversation exists
        conversationRepository.findById(conversationId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REQUEST));

        // Check if user is participant
        if (!participantRepository.isUserParticipant(conversationId, userUuid)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        // Get messages
        List<Message> messages = messageRepository.findByConversationIdOrderByCreatedAtDesc(conversationId);

        return messages.stream()
                .map(m -> mapToMessageResponse(m, userUuid))
                .collect(Collectors.toList());
    }

    /**
     * Share a post to another user via DIRECT message (Instagram-style).
     * This will find or create a DIRECT conversation and send a message with attachments containing the post link.
     */
    @Transactional
    public MessageResponse sharePostToUser(UUID postId, SharePostToUserRequest request) {
        UUID fromUserId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());

        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new AppException(ErrorCode.POST_NOT_FOUND));

        if (post.getVisibility() != com.taivs.socialmedia.enums.VisibilityPost.PUBLIC) {
            throw new AppException(ErrorCode.CANNOT_SHARE_NON_PUBLIC_POST);
        }

        UUID toUserId = request.getToUserId();
        if (toUserId.equals(fromUserId)) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        // Ensure target user exists
        userRepository.findById(toUserId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        String participantsHash = ConversationHashUtil.generateParticipantsHash(List.of(fromUserId, toUserId));
        Conversation conversation = conversationRepository.findDirectConversationByHash(participantsHash)
                .orElseGet(() -> createDirectConversation(fromUserId, toUserId, participantsHash));

        Map<String, Object> attachments = new HashMap<>();
        attachments.put("type", "POST_LINK");
        attachments.put("postId", post.getId().toString());
        attachments.put("postUrl", "/posts/" + post.getId());

        String text = (request.getMessageText() != null && !request.getMessageText().isBlank())
                ? request.getMessageText()
                : "Shared a post";

        MessageRequest msg = MessageRequest.builder()
                .conversationId(conversation.getId())
                .messageText(text)
                .attachments(attachments)
                .build();

        return sendMessage(msg, fromUserId.toString());
    }

    private Conversation createDirectConversation(UUID userA, UUID userB, String participantsHash) {
        Conversation conversation = Conversation.builder()
                .type(ConversationType.DIRECT)
                .participantsHash(participantsHash)
                .build();
        conversation = conversationRepository.save(conversation);

        // Add both participants
        addParticipant(conversation, userA);
        addParticipant(conversation, userB);

        return conversation;
    }

    private void addParticipant(Conversation conversation, UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        ConversationParticipant participant = ConversationParticipant.builder()
                .conversation(conversation)
                .user(user)
                .joinedAt(Instant.now())
                .isMuted(false)
                .build();

        participantRepository.save(participant);
    }

    /**
     * Send message
     */
    @Transactional
    public MessageResponse sendMessage(MessageRequest request) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        return sendMessage(request, userId);
    }


    @Transactional
    public MessageResponse sendMessage(MessageRequest request, String userId) {
        if (!StringUtils.hasText(userId)) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }
        UUID userUuid = UUID.fromString(userId);

        log.info("Sending message to conversation: {} by user: {}", request.getConversationId(), userId);

        // Check if conversation exists
        Conversation conversation = conversationRepository.findById(request.getConversationId())
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REQUEST));

        // Check if user is participant
        if (!participantRepository.isUserParticipant(request.getConversationId(), userUuid)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        // Get sender
        User sender = userRepository.findById(userUuid)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        // Get reply-to message if specified
        Message replyTo = null;
        if (request.getReplyToMessageId() != null) {
            replyTo = messageRepository.findById(request.getReplyToMessageId())
                    .orElse(null);
        }

        // Create message
        Message message = Message.builder()
                .conversation(conversation)
                .sender(sender)
                .messageText(request.getMessageText())
                .attachments(request.getAttachments())
                .replyTo(replyTo)
                .isEdited(false)
                .isDeleted(false)
                .build();

        message = messageRepository.save(message);

        // Update conversation last message
        conversation.setLastMessageText(request.getMessageText());
        conversation.setLastMessageAt(message.getCreatedAt());
        conversationRepository.save(conversation);

        log.info("Message sent successfully: {}", message.getId());

        // Send personalized message and conversation update to each participant
        List<ConversationParticipant> participants = participantRepository.findByConversationId(conversation.getId());
        for (ConversationParticipant participant : participants) {
            UUID participantUserId = participant.getUser().getId();
            
            // Send personalized message with correct is_me flag to each participant's private queue
            MessageResponse personalizedMessage = mapToMessageResponse(message, participantUserId);
            messagingTemplate.convertAndSendToUser(
                    participantUserId.toString(),
                    "/queue/messages/" + conversation.getId(),
                    personalizedMessage
            );
            
            // Send personalized conversation update (with unread count for each user)
            ConversationResponse convResponse = mapConversationToResponse(conversation, participantUserId);
            messagingTemplate.convertAndSendToUser(
                    participantUserId.toString(),
                    "/queue/conversations",
                    convResponse
            );
            
            // Note: NEW_MESSAGE notifications are NOT shown in notification panel
            // but conversation unread counts are still maintained via messageRead table
        }

        return mapToMessageResponse(message, userUuid);
    }

    @Transactional
    public void markAsSeen(UUID conversationId) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        log.debug("Marking conversation {} as seen by user: {}", conversationId, userId);

        // Ensure the user is a participant
        if (!participantRepository.isUserParticipant(conversationId, userUuid)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        // Single bulk INSERT — marks all unread messages as read in one round-trip
        int created = messageReadRepository.bulkMarkAsRead(conversationId, userUuid);
        
        log.debug("Created {} message_read rows for conversation {}", created, conversationId);
    }

    /**
     * Map Message to MessageResponse
     */
    private MessageResponse mapToMessageResponse(Message message, UUID currentUserId) {
        User sender = message.getSender();
        
        return MessageResponse.builder()
                .id(message.getId())
                .conversationId(message.getConversation().getId())
                .senderId(sender.getId())
                .senderUsername(sender.getUsername())
                .senderAvatar(sender.getProfilePicture())
                .senderName(sender.getFullName())
                .messageText(message.getMessageText())
                .attachments(message.getAttachments())
                .isEdited(message.getIsEdited())
                .isDeleted(message.getIsDeleted())
                .replyToMessageId(message.getReplyTo() != null ? message.getReplyTo().getId() : null)
                .createdAt(message.getCreatedAt())
                .updatedAt(message.getUpdatedAt())
                .seenAt(message.getSeenAt())
                .timeAgo(dateTimeFormatter.format(message.getCreatedAt()))
                .isMe(sender.getId().equals(currentUserId))
                .build();
    }

    /**
     * Mark message as seen (individual message seen_at)
     */
    @Transactional
    public void markMessageAsSeen(UUID messageId) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REQUEST, "Message not found"));
        
        // Don't mark own messages as seen
        if (message.getSender().getId().equals(userUuid)) {
            return;
        }
        
        // Check if user is participant
        if (!participantRepository.isUserParticipant(message.getConversation().getId(), userUuid)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        
        message.setSeenAt(Instant.now());
        messageRepository.save(message);
        
        log.debug("Message {} marked as seen by user {}", messageId, userId);
    }

    /**
     * Map Conversation to ConversationResponse
     * Similar to ConversationService.mapToConversationResponse but without circular dependency
     */
    private ConversationResponse mapConversationToResponse(Conversation conversation, UUID currentUserId) {
        List<ConversationParticipant> participants = participantRepository.findByConversationId(conversation.getId());

        List<ConversationResponse.ParticipantInfo> participantInfos = participants.stream()
                .map(p -> {
                    User user = p.getUser();
                    return ConversationResponse.ParticipantInfo.builder()
                            .userId(user.getId())
                            .username(user.getUsername())
                            .avatar(user.getProfilePicture())
                            .name(user.getFullName())
                            .isMuted(p.getIsMuted())
                            .lastSeenAt(p.getLastSeenAt())
                            .build();
                })
                .collect(Collectors.toList());

        // For DIRECT conversations, use other user's name and avatar
        String conversationName = conversation.getName();
        String conversationAvatar = conversation.getAvatarUrl();
        
        if (conversation.getType() == com.taivs.socialmedia.enums.ConversationType.DIRECT) {
            var otherParticipant = participantInfos.stream()
                    .filter(p -> !p.getUserId().equals(currentUserId))
                    .findFirst();
            
            if (otherParticipant.isPresent()) {
                conversationName = otherParticipant.get().getName();
                conversationAvatar = otherParticipant.get().getAvatar();
            }
        }

        // Calculate unread count using MessageRead
        long unreadCount = messageReadRepository.countUnreadMessagesByConversationAndUser(conversation.getId(), currentUserId);

        return ConversationResponse.builder()
                .id(conversation.getId())
                .type(conversation.getType())
                .name(conversationName)
                .avatarUrl(conversationAvatar)
                .lastMessageText(conversation.getLastMessageText())
                .lastMessageAt(conversation.getLastMessageAt())
                .participants(participantInfos)
                .createdAt(conversation.getCreatedAt())
                .updatedAt(conversation.getUpdatedAt())
                .unreadCount(unreadCount)
                .build();
    }
}



