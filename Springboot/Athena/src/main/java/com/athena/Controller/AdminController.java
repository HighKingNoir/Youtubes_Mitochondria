package com.athena.Controller;

import com.athena.DTO.*;
import com.athena.Exception.SivantisException;
import com.athena.Modal.Blockchain.ContractFunctionDetails;
import com.athena.Modal.Blockchain.ContractStatusEnum;
import com.athena.Modal.Blockchain.SivantisContractLogs;
import com.athena.Modal.Channel.Channel;
import com.athena.Modal.Channel.ChannelStatus;
import com.athena.Modal.Content.Buyer;
import com.athena.Modal.Content.Content;
import com.athena.Modal.Content.ContentEnum;
import com.athena.Modal.Content.ContentReport;
import com.athena.Modal.Transactions.ReturnBidsTransaction;
import com.athena.Modal.Transactions.SendRefundPaymentTransaction;
import com.athena.Modal.Transactions.SendWatchNowPayLaterRefundPaymentTransactions;
import com.athena.Modal.User.Users;
import com.athena.Modal.WatchNowPayLater.WatchNowPayLater;
import com.athena.Services.AdminService;
import com.athena.Services.MongoDBService;
import com.athena.Services.ResolveSmartContractFunctionCallService;
import io.reactivex.Observable;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@RestController
@RequiredArgsConstructor
@RequestMapping("/Admin")
public class AdminController {
    private final AdminService adminService;
    private final MongoDBService mongoDBService;
    private final ResolveSmartContractFunctionCallService resolveSmartContractFunctionCallService;

    @GetMapping("/Report/View")
    public ResponseEntity<List<Content>> viewReports(
            @RequestParam(name = "createdDate", required = false) String createdDate,
            @RequestParam(name = "reportRate", required = false) Double reportRate
    ){
        Query query = new Query(Criteria.where("contentEnum").is(ContentEnum.InProgress));

        if (createdDate != null && !createdDate.isEmpty() && reportRate != null) {
            Instant parsedCreationDate = Instant.parse(createdDate);
            Criteria paginationCriteria = new Criteria().orOperator(
                    Criteria.where("reportRate").lt(reportRate),
                    new Criteria().andOperator(
                            Criteria.where("reportRate").is(reportRate),
                            Criteria.where("createdDate").gt(parsedCreationDate)
                    )
            );
            query.addCriteria(paginationCriteria);
        }

        query.with(Sort.by(Sort.Order.desc("reportRate"), Sort.Order.asc("createdDate"))).limit(50);
        List<Content> videos = mongoDBService.find(query, Content.class);
        return ResponseEntity.status(HttpStatus.OK).body(videos);
    }

    @PatchMapping("/Report/Resolve")
    public ResponseEntity<Content> resolveReport(@RequestBody ResolveReportRequest resolveReportRequest){
        return new ResponseEntity<>(adminService.resolveReport(resolveReportRequest), HttpStatus.OK);
    }

    @PatchMapping("/Report/Resolve/All")
    public ResponseEntity<Content> resolveAllReports(@RequestBody ResolveReportRequest resolveReportRequest){
        return new ResponseEntity<>(adminService.resolveAllReports(resolveReportRequest), HttpStatus.OK);
    }

    @PatchMapping("/Report/Ignore")
    public ResponseEntity<Content> ignoreReport(@RequestBody ResolveReportRequest resolveReportRequest){
        Query query = new Query(Criteria.where("_id").is(resolveReportRequest.contentID()));
        Content content = mongoDBService.findOptional(query, Content.class).orElseThrow(() -> new SivantisException("Content not found"));

        int buyerCount = content.getBuyers().size();
        int reportCount = content.getContentReports().size() - resolveReportRequest.reporterIDs().size();

        double reportRate = ((double) reportCount / buyerCount) * 100.0;

        Update update = new Update().set("reportRate", reportRate)
                .pull("contentReports", Query.query(Criteria.where("reporterId").in(resolveReportRequest.reporterIDs())));

        Content updatedContent = mongoDBService.findModifyAndReturnNew(query, update, Content.class);
        if (updatedContent == null) throw new SivantisException("Content not found");
        return new ResponseEntity<>(updatedContent, HttpStatus.OK);
    }

    @PatchMapping("/Report/Ignore/All")
    public ResponseEntity<Content> ignoreAllReports(@RequestBody ResolveReportRequest resolveReportRequest){
        Query query = new Query(Criteria.where("_id").is(resolveReportRequest.contentID()));
        Content content = mongoDBService.findOptional(query, Content.class).orElseThrow(() -> new SivantisException("Content not found"));

        Update update = new Update()
                .set("reportRate", 0.0)
                .set("contentReports", new ArrayList<>());
        mongoDBService.updateFirst(query, update, Content.class);
        content.setContentReports(new ArrayList<>());
        content.setReportRate(0.0);
        return new ResponseEntity<>(content, HttpStatus.OK);
    }


    @GetMapping("/Changes")
    public ResponseEntity<AdminDashboardChangesRecord> getDashboardChanges(){
        return new ResponseEntity<>(adminService.getDashboardChanges(), HttpStatus.OK);
    }

    @GetMapping("/ToDo")
    public ResponseEntity<AdminDashboardToDoRecord> getDashboardToDo(){
        return new ResponseEntity<>(adminService.getDashboardToDo(), HttpStatus.OK);
    }

    @GetMapping("/Chart/Month")
    public ResponseEntity<List<AdminDashboardChartInfo>> getMonthChart(){
        return new ResponseEntity<>(adminService.getMonthChartData(), HttpStatus.OK);
    }

    @GetMapping("/Chart/Week")
    public ResponseEntity<List<AdminDashboardChartInfo>> getWeekChart(){
        return new ResponseEntity<>(adminService.getWeekChartData(), HttpStatus.OK);
    }

    @GetMapping("/Chart/Year")
    public ResponseEntity<List<AdminDashboardChartInfo>> getYearChart(){
        return new ResponseEntity<>(adminService.getYearChartData(), HttpStatus.OK);
    }

    @GetMapping("/Search/Channel")
    public ResponseEntity<List<Channel>> searchChannels(@RequestParam String query) {
        String regexPattern = Pattern.quote(query);

        Criteria criteria = new Criteria().orOperator(
                Criteria.where("channelName").regex(regexPattern, "i"),
                Criteria.where("_id").regex(regexPattern, "i")
        );

        return new ResponseEntity<>(mongoDBService.find(new Query(criteria).limit(10), Channel.class), HttpStatus.OK);
    }

    @GetMapping("/Search/User")
    public ResponseEntity<List<Users>> searchUser(@RequestParam String query) {
        String regexPattern = Pattern.quote(query);

        Criteria criteria = new Criteria().orOperator(
                Criteria.where("username").regex(regexPattern, "i"),
                Criteria.where("_id").regex(regexPattern, "i")
        );

        return new ResponseEntity<>(mongoDBService.find(new Query(criteria).limit(10), Users.class), HttpStatus.OK);
    }

    @GetMapping("/Channel/Request")
    public ResponseEntity<List<Channel>> getChannelRequest(
            @RequestParam(name = "nextAvailableResubmitDate", required = false) String nextAvailableResubmitDate) {

        Query query = new Query();

        Criteria criteria = Criteria.where("channelStatus")
                .is(ChannelStatus.Pending);

        if (nextAvailableResubmitDate != null && !nextAvailableResubmitDate.isBlank()) {
            Instant timestamp = Instant.parse(nextAvailableResubmitDate);
            query.addCriteria(Criteria.where("nextAvailableResubmitDate").gt(timestamp));
        }

        query.addCriteria(criteria)
                .with(Sort.by(Sort.Direction.ASC, "nextAvailableResubmitDate"))
                .limit(50);

        List<Channel> request = mongoDBService.find(query, Channel.class);

        return ResponseEntity.ok(request);
    }

    @PutMapping("/Request/Disapprove")
    public ResponseEntity<String> disapproveChannel(@RequestBody DisapproveChannelResponse disapproveChannelResponse){
        adminService.disapproveChannelRequest(disapproveChannelResponse);
        return new ResponseEntity<>("Channel has been Disapproved", HttpStatus.OK);
    }

    @PutMapping("/Request/Approve")
    public ResponseEntity<String> approveChannel(@RequestBody ApproveChannelRequest approveChannelRequest) {
        adminService.approveChannelRequest(approveChannelRequest);
        return new ResponseEntity<>("Channel has been Approved", HttpStatus.ACCEPTED);
    }

    @GetMapping("/Channel/Update")
    public ResponseEntity<List<Channel>> getAllChannelsNeedingUpdate(@RequestParam(name = "createdAt", required = false) String createdAt){
        Query query = new Query();

        Criteria criteria = Criteria.where("channelStatus")
                .is(ChannelStatus.Approved).and("awvIsUpdated").is(false);

        if (createdAt != null && !createdAt.isBlank()) {
            Instant timestamp = Instant.parse(createdAt);
            query.addCriteria(Criteria.where("createdAt").gt(timestamp));
        }

        query.addCriteria(criteria)
                .with(Sort.by(Sort.Direction.ASC, "createdAt"))
                .limit(50);

        List<Channel> channels = mongoDBService.find(query, Channel.class);

        return ResponseEntity.ok(channels);
    }

    @PutMapping("/Channel/Update/AWV")
    public ResponseEntity<String> updateAverageWeeklyViewers(@RequestBody ChannelStreamerInfoRecord channelStreamerInfoRecord)  {
        adminService.updateChannelAverageWeeklyViewers(channelStreamerInfoRecord);
        return new ResponseEntity<>("Channel has been Updated", HttpStatus.OK);
    }

    @GetMapping("/Logs/Failed")
    public ResponseEntity<List<SivantisContractLogs>> getAllFailedLogs(
            @RequestParam(name = "creationDate", required = false) String creationDate) {

        Query query = new Query();

        Criteria criteria = Criteria.where("contractTransactionReceipt.contractStatusEnum")
                .ne(ContractStatusEnum.Completed);

        if (creationDate != null && !creationDate.isBlank()) {
            Instant timestamp = Instant.parse(creationDate);
            query.addCriteria(Criteria.where("creationDate").gt(timestamp));
        }

        query.addCriteria(criteria)
                .with(Sort.by(Sort.Direction.ASC, "creationDate"))
                .limit(50);

        List<SivantisContractLogs> failedLogs = mongoDBService.find(query, SivantisContractLogs.class);

        return ResponseEntity.ok(failedLogs);
    }

    @GetMapping("/Logs/Latest")
    public ResponseEntity<List<SivantisContractLogs>> getLatestLogs(@RequestParam(name = "creationDate", required = false) String creationDate) {
        Query query = new Query();

        if (creationDate != null && !creationDate.isBlank()) {
            Instant timestamp = Instant.parse(creationDate);
            query.addCriteria(Criteria.where("creationDate").lt(timestamp));
        }

        query.with(Sort.by(Sort.Direction.DESC, "creationDate"))
                .limit(50);

        List<SivantisContractLogs> logs = mongoDBService.find(query, SivantisContractLogs.class);
        return ResponseEntity.ok(logs);
    }

    @PutMapping("/Resolve/Single")
    public ResponseEntity<String> resolveSingleFunctionContactLog(@RequestParam String logID) {
        resolveSmartContractFunctionCallService.resolveSingleFunctionContactLog(logID);
        return new ResponseEntity<>("Resolve Submitted", HttpStatus.OK);
    }

    @PutMapping("/Resolve/Multi")
    public ResponseEntity<String> resolveMultiFunctionContactLog(@RequestParam String logID) {
        resolveSmartContractFunctionCallService.resolveMultiCall(logID);
        return new ResponseEntity<>("Resolve Submitted", HttpStatus.OK);
    }

    @PutMapping("/Resolve/Batch")
    public ResponseEntity<String> resolveBatchFunctionContactLog(@RequestParam String logID) {
        resolveSmartContractFunctionCallService.resolveBatchCall(logID);
        return new ResponseEntity<>("Resolve Submitted", HttpStatus.OK);
    }


    @PutMapping("/Resolve/Split")
    public ResponseEntity<String> SplitMultiFunctionContactLog(@RequestParam String logID) {
        resolveSmartContractFunctionCallService.splitMultiCall(logID);
        return new ResponseEntity<>("Resolve Submitted", HttpStatus.OK);
    }

    @PutMapping("/Resolve/OnChain")
    public ResponseEntity<String> resolveContactLogOnChain(@RequestParam String logID) {
        resolveSmartContractFunctionCallService.resolveOnChain(logID);
        return new ResponseEntity<>("Resolve Submitted", HttpStatus.OK);
    }

}
