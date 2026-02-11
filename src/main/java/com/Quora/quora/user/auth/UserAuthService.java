package com.Quora.quora.user.auth;

import com.Quora.quora.user.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class UserAuthService {

    @Autowired
    private UserRepository userRepository;
    @Autowired private UserMapperService userMapperService;

    public UserProfileDto registerUser(UserDto userDto){
        if(userRepository.existsByEmail(userDto.getEmail())) {
            throw new RuntimeException("Email already taken");
        }
        User user = User.builder()
                .userName(userDto.getUserName())
                .email(userDto.getEmail())
                .password(userDto.getPassword())
                .build();
        User savedUser=userRepository.save(user);
        return userMapperService.mapUserToProfileDto(savedUser);
    }

    public UserProfileDto login(UserLoginDto loginDto){
        User loginUser=userRepository.findByEmail(loginDto.getEmail());
        if(loginUser==null){
            throw new RuntimeException("User not found,Please check your credentials");
        }

        return userMapperService.mapUserToProfileDto(loginUser);
    }

}
