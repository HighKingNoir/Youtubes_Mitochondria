package com.athena.Controller;

import com.athena.DTO.*;
import com.athena.Exception.SivantisException;
import com.athena.Modal.Blockchain.ContractFunctionDetails;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Content.ContentEnum;
import com.athena.Modal.User.Users;
import com.athena.Services.JwtService;
import com.athena.Services.MongoDBService;
import com.athena.Services.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;


@RestController
@RequiredArgsConstructor
@RequestMapping("/User")
public class UserController {
    private final JwtService jwtService;
    private final UserService userService;
    private final MongoDBService mongoDBService;

    @GetMapping("")
    public ResponseEntity<Users> getUser(Authentication authentication){
        String principalName = authentication.getName();

        Query userQuery = new Query(Criteria.where("username").is(principalName));
        Users user = mongoDBService.findOptional(userQuery, Users.class).orElseThrow(
                () -> new SivantisException("User not found with name " + authentication.getName())
        );
        return new ResponseEntity<>(user ,HttpStatus.OK);
    }

    @GetMapping ("/ActiveHype")
    public ResponseEntity<BigDecimal> allActiveHype(@RequestHeader("Authorization") String jwt){
        String userId = jwtService.extractUserId(jwt);
        Query query = new Query(Criteria.where("creatorId").is(userId).and("contentEnum").is(ContentEnum.Active));
        query.fields().include("_id").include("hype");
        List<Content> activeContent = mongoDBService.find(query, Content.class);

        BigDecimal totalActiveHype = activeContent.stream()
                .map(Content::getHype)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ResponseEntity<>(totalActiveHype, HttpStatus.OK);
    }

    @PutMapping ("/Toggle2FA")
    public ResponseEntity<AuthenticationResponse> toggle2FA(@RequestParam(required = false) String code, @RequestHeader("Authorization") String jwt) throws Exception {
        return new ResponseEntity<>(userService.toggle2FA(code, jwt), HttpStatus.OK);
    }

    @PutMapping ("/Change/Password")
    public ResponseEntity<AuthenticationResponse> changePassword(@RequestBody @Valid PasswordChangeRequest passwordChangeRequest, @RequestHeader("Authorization") String jwt) throws Exception {
        return new ResponseEntity<>(userService.changePassword(passwordChangeRequest, jwt) , HttpStatus.OK);
    }

    @PatchMapping("/PersonalWallet")
    public ResponseEntity<AuthenticationResponse> setUserPersonalWallet(@RequestBody PersonalWalletRequest personalWalletRequest, @RequestHeader("Authorization") String jwt) throws Exception {
        return new ResponseEntity<>(userService.setPersonalWallet(personalWalletRequest, jwt), HttpStatus.OK);
    }

    @PutMapping ("/Change/Email")
    public ResponseEntity<AuthenticationResponse> changeEmail(@RequestBody @Valid ChangeEmailRequest changeEmailRequest, @RequestHeader("Authorization") String jwt) throws Exception {
        return new ResponseEntity<>(userService.changeEmail(changeEmailRequest, jwt) , HttpStatus.OK);
    }

    @PutMapping ("/Change/Email/Initiate/{newEmail}")
    public ResponseEntity<String> changeEmailInitiation(@PathVariable() String newEmail, @RequestHeader("Authorization") String jwt) throws Exception {
        userService.changeEmailInitiation(newEmail, jwt);
        return new ResponseEntity<>("Email Change Initiated", HttpStatus.OK);
    }

    @PutMapping ("/Change/Username")
    public ResponseEntity<AuthenticationResponse> changeUsername(@RequestBody @Valid UsernameChangeRequest usernameChangeRequest, @RequestHeader("Authorization") String jwt) throws Exception {
        return new ResponseEntity<>(userService.changeUsername(usernameChangeRequest, jwt) , HttpStatus.OK);
    }

    @PutMapping("/Delete")
    public ResponseEntity<AuthenticationResponse> deleteUser(@RequestParam(required = false) String code, @RequestHeader("Authorization") String jwt) throws Exception {
        return new ResponseEntity<>(userService.deleteUser(code, jwt) , HttpStatus.OK);
    }
}
