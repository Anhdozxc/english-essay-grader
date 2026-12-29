package com.bandcraft.ai.user;

import com.bandcraft.ai.security.AuthenticatedUser;
import com.bandcraft.ai.user.dto.UpdateUserProfileRequest;
import com.bandcraft.ai.user.dto.UserProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Tag(name = "User Profile", description = "Authenticated user profile, IELTS goals, and quota endpoints")
@SecurityRequirement(name = "bearerAuth")
public class UserProfileController {

    private final UserProfileService userProfileService;

    public UserProfileController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user's profile and daily credit quota")
    public ResponseEntity<UserProfileResponse> getCurrentUser(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(userProfileService.getProfile(currentUser.id()));
    }

    @PutMapping("/me")
    @Operation(summary = "Update current authenticated user's profile and IELTS learning goals")
    public ResponseEntity<UserProfileResponse> updateCurrentUser(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody UpdateUserProfileRequest request
    ) {
        return ResponseEntity.ok(userProfileService.updateProfile(currentUser.id(), request));
    }
}
