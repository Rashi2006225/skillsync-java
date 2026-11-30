package com.skillsynch.service;

import com.skillsynch.model.Role;
import com.skillsynch.model.User;
import com.skillsynch.repository.UserRepository;
import org.bson.types.ObjectId;

/** One shared check for every admin-only service: is this user an active ADMIN? */
final class AdminAccess {

    private final UserRepository userRepository = new UserRepository();

    void require(ObjectId userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Admin access required"));
        if (user.getRole() != Role.ADMIN || !user.isActive()) {
            throw new IllegalArgumentException("Admin access required");
        }
    }
}
