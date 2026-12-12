package com.athena.DTO;

import com.athena.Modal.Channel.StreamerInfo;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TournamentEntryRequest {
    @Size(min = 1, max = 20, message = "Input length must be between 1 and 15 characters.")
    @Pattern(regexp = "^[a-zA-Z]{1,20}$", message = "Input must consist only of lowercase letters, uppercase letters, digits, underscores, and hyphens.")
    private String name;
    private String type;
    private String youtubeLogo;
}
