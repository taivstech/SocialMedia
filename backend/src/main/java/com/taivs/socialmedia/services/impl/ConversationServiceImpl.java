package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.ConversationService;
import com.taivs.socialmedia.dtos.request.ConversationRequest;
import com.taivs.socialmedia.dtos.response.ConversationResponse;
import com.taivs.socialmedia.models.Conversation;
import com.taivs.socialmedia.models.ConversationParticipant;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.enums.ConversationType;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.ConversationParticipantRepository;
import com.taivs.socialmedia.repositories.ConversationRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import com.taivs.socialmedia.utils.ConversationHashUtil;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConversationServiceImpl implements ConversationService {

    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository participantRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final com.taivs.socialmedia.repositories.MessageRepository messageRepository;
    private final com.taivs.socialmedia.repositories.MessageReadRepository messageReadRepository;

    /**
     * Create a system message (e.g., "User X created this group")
     */
    private void createSystemMessage(Conversation conversation, UUID actorId, String messageText) {
        try {
            User actor = userRepository.findById(actorId).orElse(null);
            
            com.taivs.socialmedia.models.Message systemMessage = com.taivs.socialmedia.models.Message.builder()
                    .conversation(conversation)
                    .sender(actor)
                    .messageText(messageText)
                    .isEdited(false)
                    .isDeleted(false)
                    .build();
                    
            messageRepository.save(systemMessage);
            
            // Update conversation last message
            conversation.setLastMessageText(messageText);
            conversation.setLastMessageAt(systemMessage.getCreatedAt());
            conversationRepository.save(conversation);
            
            log.info("Created system message for conversation {}: {}", conversation.getId(), messageText);
        } catch (Exception e) {
            log.warn("Failed to create system message for conversation {}", conversation.getId(), e);
        }
    }

    public List<ConversationResponse> getMyConversations() {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        log.info("Getting conversations for user: {}", userId);

        List<Conversation> conversations = conversationRepository.findByParticipantUserId(userUuid);

        return conversations.stream()
                .map(conv -> mapToConversationResponse(conv, userUuid))
                .collect(Collectors.toList());
    }

    @Transactional
    public ConversationResponse createConversation(ConversationRequest request) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        log.info("Creating {} conversation for user: {}", request.getType(), userId);

        if (request.getType() == ConversationType.DIRECT) {
            return createDirectConversation(request, userUuid);
        } else if (request.getType() == ConversationType.GROUP) {
            return createGroupConversation(request, userUuid);
        }

        throw new AppException(ErrorCode.INVALID_REQUEST);
    }

    /**
     * Create direct conversation (1-on-1)
     */
    private ConversationResponse createDirectConversation(ConversationRequest request, UUID currentUserId) {
        if (request.getParticipantIds() == null || request.getParticipantIds().size() != 1) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        UUID otherUserId = request.getParticipantIds().get(0);
        
        // Check if direct conversation already exists
        String participantsHash = ConversationHashUtil.generateParticipantsHash(List.of(currentUserId, otherUserId));
        
        var existing = conversationRepository.findDirectConversationByHash(participantsHash);
        if (existing.isPresent()) {
            log.info("Direct conversation already exists: {}", existing.get().getId());
            return mapToConversationResponse(existing.get(), currentUserId);
        }

        // Create new conversation
        Conversation conversation = Conversation.builder()
                .type(ConversationType.DIRECT)
                .participantsHash(participantsHash)
                .build();

        conversation = conversationRepository.save(conversation);

        // Add participants
        addParticipant(conversation, currentUserId);
        addParticipant(conversation, otherUserId);

        log.info("Created direct conversation: {}", conversation.getId());

        // Notify both participants so their sidebar updates without refresh
        notifyConversationCreated(conversation, List.of(currentUserId, otherUserId));

        return mapToConversationResponse(conversation, currentUserId);
    }

    /**
     * Create group conversation
     */
    private ConversationResponse createGroupConversation(ConversationRequest request, UUID currentUserId) {
        if (request.getParticipantIds() == null || request.getParticipantIds().isEmpty()) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        // Create conversation
        Conversation conversation = Conversation.builder()
                .type(ConversationType.GROUP)
                .name(request.getName())
                .avatarUrl(request.getAvatarUrl())
                .build();

        conversation = conversationRepository.save(conversation);

        // Add current user as participant
        addParticipant(conversation, currentUserId);

        // Add other participants
        for (UUID participantId : request.getParticipantIds()) {
            if (!participantId.equals(currentUserId)) {
                addParticipant(conversation, participantId);
            }
        }

        log.info("Created group conversation: {}", conversation.getId());

        // Create system message: "User created this group"
        User creator = userRepository.findById(currentUserId).orElse(null);
        if (creator != null) {
            String creatorName = creator.getFullName() != null && !creator.getFullName().isBlank()
                    ? creator.getFullName()
                    : creator.getUsername();
            createSystemMessage(conversation, currentUserId, creatorName + " đã tạo nhóm chat này");
        }

        // Notify all participants so their sidebar updates without refresh
        List<UUID> notifyIds = new ArrayList<>();
        notifyIds.add(currentUserId);
        notifyIds.addAll(request.getParticipantIds());
        notifyConversationCreated(conversation, notifyIds);

        return mapToConversationResponse(conversation, currentUserId);
    }

    /**
     * Push newly-created conversation to all participants via WS user queue.
     * This prevents "only creator sees the group chat" until others refresh.
     *
     * Destination: /user/queue/conversations
     */
    private void notifyConversationCreated(Conversation conversation, List<UUID> participantIds) {
        if (participantIds == null || participantIds.isEmpty()) return;

        participantIds.stream()
                .filter(id -> id != null)
                .distinct()
                .forEach(userId -> {
                    try {
                        // For DIRECT chats, name/avatar is different per recipient, so map per userId.
                        ConversationResponse payload = mapToConversationResponse(conversation, userId);
                        messagingTemplate.convertAndSendToUser(
                                userId.toString(),
                                "/queue/conversations",
                                payload
                        );
                    } catch (Exception e) {
                        log.warn("Failed to notify user {} about new conversation {}", userId, conversation.getId(), e);
                    }
                });
    }

    /**
     * Add participant to conversation
     */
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

    private ConversationResponse mapToConversationResponse(Conversation conversation, UUID currentUserId) {
        // Get participants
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
        
        if (conversation.getType() == ConversationType.DIRECT) {
            var otherParticipant = participantInfos.stream()
                    .filter(p -> !p.getUserId().equals(currentUserId))
                    .findFirst();
            
            if (otherParticipant.isPresent()) {
                conversationName = otherParticipant.get().getName();
                conversationAvatar = otherParticipant.get().getAvatar();
            }
        }

        // Calculate unread count for current user using MessageRead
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



