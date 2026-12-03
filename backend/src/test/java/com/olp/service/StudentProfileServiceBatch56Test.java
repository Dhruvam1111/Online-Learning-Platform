package com.olp.service;

import com.olp.entity.User;
import com.olp.repository.StudentProfileRepository;
import com.olp.repository.UserRepository;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentProfileServiceBatch56Test {
    @Test void rejectsNullUpdateBeforeAccessingRepositories() {
        UserRepository users = mock(UserRepository.class);
        StudentProfileRepository profiles = mock(StudentProfileRepository.class);
        var service = new StudentProfileService(users, profiles);
        User student = new User("Sam", "sam@example.org", "hash", "student", "active");
        student.setId(5);
        var error = assertThrows(IllegalArgumentException.class,
                () -> service.updateProfile(student, null));
        assertEquals("Request body cannot be null", error.getMessage());
        verifyNoInteractions(users, profiles);
    }
}
