package com.athena.DTO;

import java.lang.reflect.Array;
import java.util.ArrayList;

public record ResolveReportRequest(
        String contentID,
        ArrayList<String> reporterIDs
) {
}
