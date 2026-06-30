package com.taivs.socialmedia.services;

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
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import com.taivs.socialmedia.utils.ConversationHashUtil;

public interface ConversationService {
    public List<ConversationResponse> getMyConversations();
    public ConversationResponse createConversation(ConversationRequest request);
}
