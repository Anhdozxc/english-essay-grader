package com.bandcraft.ai.user;

import com.bandcraft.ai.common.exception.ResourceNotFoundException;
import com.bandcraft.ai.user.dto.UpdateUserProfileRequest;
import com.bandcraft.ai.user.dto.UserProfileResponse;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserProfileService {

    private final UserRepository userRepository;

    public UserProfileService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found."));
        return UserProfileResponse.from(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(UUID userId, UpdateUserProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found."));

        user.setFullName(request.fullName().trim());
        user.setCurrentLevel(
                request.currentLevel() == null || request.currentLevel().isBlank()
                        ? null
                        : request.currentLevel().trim()
        );
        user.setTargetBand(request.targetBand());
        user.setTargetExamDate(request.targetExamDate());
        user.setFeedbackLanguage(request.feedbackLanguage());

        User saved = userRepository.saveAndFlush(user);
        return UserProfileResponse.from(saved);
    }
}
