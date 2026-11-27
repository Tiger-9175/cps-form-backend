package avicit.form.annotation.entity;

import java.math.BigDecimal;
import java.util.Date;

/** 标注员档案（AN_MEMBER）。 */
public class AnMember {

    private Long id;
    private String userId;
    private String userName;
    private String avatarUrl;
    private String levelNo;
    private String skills;
    private String status;
    private Long totalClaimed;
    private Long totalDone;
    private Long totalPassed;
    private BigDecimal passRate;
    private BigDecimal totalPoints;
    private Date joinTime;
    private Date lastActiveTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public String getLevelNo() { return levelNo; }
    public void setLevelNo(String levelNo) { this.levelNo = levelNo; }

    public String getSkills() { return skills; }
    public void setSkills(String skills) { this.skills = skills; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getTotalClaimed() { return totalClaimed; }
    public void setTotalClaimed(Long totalClaimed) { this.totalClaimed = totalClaimed; }

    public Long getTotalDone() { return totalDone; }
    public void setTotalDone(Long totalDone) { this.totalDone = totalDone; }

    public Long getTotalPassed() { return totalPassed; }
    public void setTotalPassed(Long totalPassed) { this.totalPassed = totalPassed; }

    public BigDecimal getPassRate() { return passRate; }
    public void setPassRate(BigDecimal passRate) { this.passRate = passRate; }

    public BigDecimal getTotalPoints() { return totalPoints; }
    public void setTotalPoints(BigDecimal totalPoints) { this.totalPoints = totalPoints; }

    public Date getJoinTime() { return joinTime; }
    public void setJoinTime(Date joinTime) { this.joinTime = joinTime; }

    public Date getLastActiveTime() { return lastActiveTime; }
    public void setLastActiveTime(Date lastActiveTime) { this.lastActiveTime = lastActiveTime; }
}
