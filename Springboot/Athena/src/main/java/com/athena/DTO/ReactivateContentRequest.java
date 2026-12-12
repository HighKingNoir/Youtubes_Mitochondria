package com.athena.DTO;


public record ReactivateContentRequest(
        String contentID,
        DateInfo releaseDate,
        Integer numbBidders,
        Integer startingCost
) {

}
