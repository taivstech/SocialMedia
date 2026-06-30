package com.taivs.socialmedia.services;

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
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.util.StringUtils;

public interface MessageService {
    public List<MessageResponse> getMessages(UUID conversationId);
    public MessageResponse sharePostToUser(UUID postId, SharePostToUserRequest request);
    public MessageResponse sendMessage(MessageRequest request);
    public MessageResponse sendMessage(MessageRequest request, String userId);
    public void markAsSeen(UUID conversationId);
    public void markMessageAsSeen(UUID messageId);
}
