package com.athena.Modal.Job;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;



@Data
@Builder
@Document
@NoArgsConstructor
@AllArgsConstructor
public class Jobs {
    @Id
    private JobType jobType;
}
