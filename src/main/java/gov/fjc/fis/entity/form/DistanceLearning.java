package gov.fjc.fis.entity.form;

import gov.fjc.fis.entity.Activity;
import gov.fjc.fis.entity.Division;
import io.jmix.core.DeletePolicy;
import io.jmix.core.entity.annotation.OnDeleteInverse;
import io.jmix.core.metamodel.annotation.InstanceName;
import io.jmix.core.metamodel.annotation.JmixEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@JmixEntity
@Table(name = "FIS_DISTANCE_LEARNING", indexes = {
        @Index(name = "IDX_FIS_DISTANCE_LEARNING_DIVISION", columnList = "DIVISION_ID"),
        @Index(name = "IDX_FIS_DISTANCE_LEARNING_ACTIVITY", columnList = "ACTIVITY_ID")
})
@Entity(name = "fis_DistanceLearning")
public class DistanceLearning {
    @Column(name = "ID", nullable = false)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @OnDeleteInverse(DeletePolicy.DENY)
    @JoinColumn(name = "DIVISION_ID", nullable = false)
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Division division;

    @OnDeleteInverse(DeletePolicy.UNLINK)
    @JoinColumn(name = "ACTIVITY_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private Activity activity;

    @Pattern(message = "Activity number must contain 4 digits", regexp = "^[0-9]{4}$")
    @Column(name = "ACTIVITY_NUMBER", length = 4)
    private String activityNumber;

    @InstanceName
    @Column(name = "TITLE", nullable = false)
    @NotNull
    private String title;

    @Column(name = "TYPE_AUDIO")
    private Boolean typeAudio;

    @Column(name = "TYPE_VIDEO")
    private Boolean typeVideo;

    @Column(name = "TYPE_WEBINAR")
    private Boolean typeWebinar;

    @Column(name = "TYPE_ELEARNING")
    private Boolean typeElearning;

    @Column(name = "PROGRAM_LEADER")
    private String programLeader;

    @Column(name = "START_DATE")
    private LocalDate startDate;

    @Column(name = "END_DATE")
    private LocalDate endDate;

    @Column(name = "OBJECTIVES")
    @Lob
    private String objectives;

    @Column(name = "TOPICS")
    @Lob
    private String topics;

    @Column(name = "JUSTIFICATION")
    @Lob
    private String justification;

    @Column(name = "AUDIENCE_CHIEFJUDGE_CIRCUIT")
    private Boolean audienceChiefjudgeCircuit;

    @Column(name = "AUDIENCE_CHIEFJUDGE_DISTRICT")
    private Boolean audienceChiefjudgeDistrict;

    @Column(name = "AUDIENCE_CHIEFJUDGE_BANKRUPTCY")
    private Boolean audienceChiefjudgeBankruptcy;

    @Column(name = "VERSION", nullable = false)
    @Version
    private Integer version;

    @CreatedBy
    @Column(name = "CREATED_BY")
    private String createdBy;

    @CreatedDate
    @Column(name = "CREATED_DATE")
    private OffsetDateTime createdDate;

    @LastModifiedBy
    @Column(name = "LAST_MODIFIED_BY")
    private String lastModifiedBy;

    @LastModifiedDate
    @Column(name = "LAST_MODIFIED_DATE")
    private OffsetDateTime lastModifiedDate;

    public Boolean getAudienceChiefjudgeBankruptcy() {
        return audienceChiefjudgeBankruptcy;
    }

    public void setAudienceChiefjudgeBankruptcy(Boolean audienceChiefjudgeBankruptcy) {
        this.audienceChiefjudgeBankruptcy = audienceChiefjudgeBankruptcy;
    }

    public Boolean getAudienceChiefjudgeDistrict() {
        return audienceChiefjudgeDistrict;
    }

    public void setAudienceChiefjudgeDistrict(Boolean audienceChiefjudgeDistrict) {
        this.audienceChiefjudgeDistrict = audienceChiefjudgeDistrict;
    }

    public Boolean getAudienceChiefjudgeCircuit() {
        return audienceChiefjudgeCircuit;
    }

    public void setAudienceChiefjudgeCircuit(Boolean audienceChiefjudgeCircuit) {
        this.audienceChiefjudgeCircuit = audienceChiefjudgeCircuit;
    }

    public String getJustification() {
        return justification;
    }

    public void setJustification(String justification) {
        this.justification = justification;
    }

    public String getTopics() {
        return topics;
    }

    public void setTopics(String topics) {
        this.topics = topics;
    }

    public String getObjectives() {
        return objectives;
    }

    public void setObjectives(String objectives) {
        this.objectives = objectives;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public String getProgramLeader() {
        return programLeader;
    }

    public void setProgramLeader(String programLeader) {
        this.programLeader = programLeader;
    }

    public Boolean getTypeElearning() {
        return typeElearning;
    }

    public void setTypeElearning(Boolean typeElearning) {
        this.typeElearning = typeElearning;
    }

    public Boolean getTypeWebinar() {
        return typeWebinar;
    }

    public void setTypeWebinar(Boolean typeWebinar) {
        this.typeWebinar = typeWebinar;
    }

    public Boolean getTypeVideo() {
        return typeVideo;
    }

    public void setTypeVideo(Boolean typeVideo) {
        this.typeVideo = typeVideo;
    }

    public Boolean getTypeAudio() {
        return typeAudio;
    }

    public void setTypeAudio(Boolean typeAudio) {
        this.typeAudio = typeAudio;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getActivityNumber() {
        return activityNumber;
    }

    public void setActivityNumber(String activityNumber) {
        this.activityNumber = activityNumber;
    }

    public Activity getActivity() {
        return activity;
    }

    public void setActivity(Activity activity) {
        this.activity = activity;
    }

    public Division getDivision() {
        return division;
    }

    public void setDivision(Division division) {
        this.division = division;
    }

    public OffsetDateTime getLastModifiedDate() {
        return lastModifiedDate;
    }

    public void setLastModifiedDate(OffsetDateTime lastModifiedDate) {
        this.lastModifiedDate = lastModifiedDate;
    }

    public String getLastModifiedBy() {
        return lastModifiedBy;
    }

    public void setLastModifiedBy(String lastModifiedBy) {
        this.lastModifiedBy = lastModifiedBy;
    }

    public OffsetDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(OffsetDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

}
