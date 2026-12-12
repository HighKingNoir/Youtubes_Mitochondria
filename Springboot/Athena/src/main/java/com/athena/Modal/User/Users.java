package com.athena.Modal.User;

import lombok.*;
import org.jspecify.annotations.NonNull;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.web3j.abi.datatypes.Bool;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document()
public class Users implements UserDetails {

    @Id
    //The user's ID
    private String userId;

    private boolean isContentCreator;

    private Instant lastWeeklyManaSentAt;

    private String googleSubject;

    //The user's username
    @Indexed(name = "username_index", unique = true)
    private String username;

    private Boolean deleteRequest;

    private Instant deleteAccountDate;

    //The user's password
    private String password;

    private Instant creationDate;

    private Boolean mfaEnabled;

    private String mfaSecret;

    private String secret;

    private Instant secretExpiration;

    @Indexed(unique = true)
    private String email;

    //Weather the user is an Admin, Customer, or Employee
    private Role role;

    //Is enabled after verifying the user's email
    @Getter
    private boolean enabled;

    //The crypto wallet mana will be sent to
    private String personalWallet;

    private String scheduledPersonalWallet;

    //The state of weather the user violated any content policy
    private Boolean isViolator;

    //The current tier of the user based on the amount of hype generated
    private Integer rank;

    //Total number of videos posted
    private Integer videosPosted;

    //The total hype the user has generated
    private Double totalHype;

    //The number of allowed undeveloped videos the user can create
    private Integer allowedDevelopingVideos;

    private boolean contentCreatorPending;

    private Instant nextWalletChangeTime;

    private NewEmailInfo newEmailInfo;

    private boolean broughtArchonPass;

    private boolean broughtMasterPass;

    private Boolean isBanned;

    private LocalDate unbanDate;

    public @NonNull Collection<? extends GrantedAuthority> getAuthorities() {
        return role.getAuthorities();
    }

    public boolean isAccountNonExpired() {
        return true;
    }

    public boolean isAccountNonLocked() {
        return !isBanned;
    }

    public boolean isCredentialsNonExpired() {
        return true;
    }

}
