package wrathbrasil.domain.authPanda;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "account")
@Data
public class AccountPanda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "username", length = 32, nullable = false)
    private String username;

    @Column(name = "sha_pass_hash", length = 40, nullable = false)
    private String shaPassHash;

    @Column(name = "sessionkey", length = 80)
    private String sessionKey;

    @Column(name = "v", length = 64)
    private String v;

    @Column(name = "s", length = 64)
    private String s;

    @Column(name = "token_key", length = 100)
    private String tokenKey;

    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "reg_mail", length = 255)
    private String regMail;

    @Column(name = "joindate", nullable = false)
    private LocalDateTime joinDate;

    @Column(name = "last_ip", length = 15)
    private String lastIp;

    @Column(name = "failed_logins", nullable = false)
    private Integer failedLogins = 0;

    @Column(name = "locked", nullable = false)
    private Integer locked = 0;

    @Column(name = "last_login")
    private LocalDateTime lastLogin;

    @Column(name = "online", nullable = false)
    private Integer online = 0;

    @Column(name = "expansion", nullable = false)
    private Integer expansion = 5;

    @Column(name = "mutetime", nullable = false)
    private Long muteTime = 0L;

    @Column(name = "mutereason", length = 255)
    private String muteReason = "";

    @Column(name = "muteby", length = 50)
    private String mutedBy = "";

    @Column(name = "locale", nullable = false)
    private Integer locale = 0;

    @Column(name = "os", length = 4)
    private String os = "";

    @Column(name = "recruiter", nullable = false)
    private Integer recruiter = 0;

    @Column(name = "member_id")
    private Integer memberId = 0;

    @Column(name = "`rank`")
    private Integer rank = 0;

    @Column(name = "staff_id")
    private Integer staffId = 0;

    @Column(name = "vp", nullable = false)
    private Integer vp = 0;

    @Column(name = "dp", nullable = false)
    private Integer dp = 0;

    @Column(name = "isactive", length = 50)
    private String isActive = "1";

    @Column(name = "activation", length = 256)
    private String activation = "";

    @Column(name = "invited_by", length = 32)
    private String invitedBy = "";

    @Column(name = "inv_friend_acc", length = 32)
    private String invFriendAcc = "";

    @Column(name = "rewarded")
    private Integer rewarded = 0;

    @Column(name = "flags")
    private Integer flags = 0;

    @Column(name = "gmlevel", nullable = false)
    private Integer gmLevel = 0;

    @Column(name = "active_realm_id")
    private Integer activeRealmId = 0;

    @Column(name = "online_mute_timer")
    private Long onlineMuteTimer = 0L;

    @Column(name = "active_mute_id")
    private Integer activeMuteId = 0;

    @Column(name = "verified")
    private Integer verified = 0;

    @Column(name = "cash")
    private Integer cash = 0;

    @Column(name = "is_free")
    private Integer isFree = 0;

    @Column(name = "is_temp")
    private Integer isTemp = 0;

    @Column(name = "unban_count")
    private Integer unbanCount = 0;

    @Column(name = "antierror")
    private Integer antierror = 0;

    @Column(name = "attached")
    private Integer attached = 0;

    @Column(name = "passchange")
    private Integer passchange = 0;

    @Column(name = "vote_time")
    private Long voteTime = 0L;

    @Column(name = "hwid", length = 40)
    private String hwid = "";
}
