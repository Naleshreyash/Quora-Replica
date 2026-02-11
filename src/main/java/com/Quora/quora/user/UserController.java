package com.Quora.quora.user;


import com.Quora.quora.user.auth.UserAuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserAuthService userAuthService;

    @PostMapping("/signup")
    public ResponseEntity<UserProfileDto> registerUser(@RequestBody  UserDto userDto){
        UserProfileDto userProfileDto = userAuthService.registerUser(userDto);
        return ResponseEntity.ok(userProfileDto);
    }


}