package com.athena.Modal.Content;

import com.athena.Modal.Blockchain.BlockchainInteractionStatusEnum;
import com.athena.Modal.Blockchain.ContractEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@Document
@AllArgsConstructor
@NoArgsConstructor
@Builder
@CompoundIndexes({
        @CompoundIndex(
                name = "idx_privacy_active_only",
                def = "{ 'contentEnum': 1, 'lastPrivacyCheck': 1 }",
                partialFilter = "{ 'isComplete': true }"
        ),

        @CompoundIndex(
                name = "idx_daily_check",
                def = "{ 'contentEnum': 1, 'lastDailyCheckAt': 1 }"
        )

})
public class Content {

    @Id
    //The ID of the content
    private String contentId;

    //Distinguishes whether the content is a Draft, Active, or Inactive
    private ContentEnum contentEnum;

    //Is the video already produced (I.e. Did the user create the main video already or is it still under production)
    private Boolean isComplete;

    //The content's name
    private String contentName;

    //The trailer video ID
    private String youtubeTrailerVideoID;

    //The maximum number of bidders
    private int numbBidders;

    //The description of the YouTube video
    private String description;

    //The starting cost of the Content
    private int startingCost;

    //The creator's ID
    @Indexed(name = "creatorID_index")
    private String creatorId;

    //List of buyer's userID and the amount they spent in Mana
    private List<Buyer> buyers;

    //The Created date
    private Instant createdDate;

    //The Release date for the YouTube Video
    private LocalDate releaseDate;

    //The Thumbnail of the video
    private String thumbnail;

    //The amount of hype this content has generated
    private BigDecimal hype;

    //Distinguishes whether the content is an Innovation, Invention, Short Film, Sports, or Movie
    private String contentType;

    private Instant lastPrivacyCheck;

    private Instant lastDailyCheckAt;

    private BlockchainInteractionStatusEnum dailyCheckupStatus;

    //How long the video last
    private Duration duration;

    //The main video ID
    @Indexed(unique = true, sparse = true)
    private String youtubeMainVideoID;

    //The username of the user's YouTube channel
    private String youtubeUsername;

    //The profile picture of the user's YouTube channel
    private String youtubeProfilePicture;

    //The state of weather the user violated any content policy
    private Boolean isViolator;

    private Boolean sentEmails;

    private Instant activeDate;

    private ArrayList<ContentReport> contentReports;

    private boolean pendingCreatorApproval;

    private Double reportRate;


}
