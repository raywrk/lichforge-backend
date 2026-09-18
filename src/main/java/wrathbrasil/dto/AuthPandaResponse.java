package wrathbrasil.dto;

public class AuthPandaResponse {

    private String token;
    private String tokenType = "Bearer";
    private Long expiresIn;
    private UserInfo user;

    public AuthPandaResponse() {
    }

    public AuthPandaResponse(String token, String tokenType, Long expiresIn, UserInfo user) {
        this.token = token;
        this.tokenType = tokenType;
        this.expiresIn = expiresIn;
        this.user = user;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public Long getExpiresIn() {
        return expiresIn;
    }

    public void setExpiresIn(Long expiresIn) {
        this.expiresIn = expiresIn;
    }

    public UserInfo getUser() {
        return user;
    }

    public void setUser(UserInfo user) {
        this.user = user;
    }

    public static class UserInfo {
        private Integer id;
        private String username;
        private String email;
        private Integer gmLevel;
        private Integer expansion;
        private Integer locked;
        private Integer online;
        private String joinDate;
        private String lastLogin;
        private Integer dp;
        private Integer vp;

        public UserInfo() {
        }

        public UserInfo(Integer id, String username, String email, Integer gmLevel, Integer expansion) {
            this.id = id;
            this.username = username;
            this.email = email;
            this.gmLevel = gmLevel;
            this.expansion = expansion;
        }

        public Integer getId() { return id; }
        public void setId(Integer id) { this.id = id; }

        @Deprecated
        public Integer getAccountId() { return id; }
        @Deprecated
        public void setAccountId(Integer accountId) { this.id = accountId; }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public Integer getGmLevel() {
            return gmLevel;
        }

        public void setGmLevel(Integer gmLevel) {
            this.gmLevel = gmLevel;
        }

        public Integer getExpansion() {
            return expansion;
        }

        public void setExpansion(Integer expansion) {
            this.expansion = expansion;
        }

        public Integer getLocked() { return locked; }
        public void setLocked(Integer locked) { this.locked = locked; }

        public Integer getOnline() { return online; }
        public void setOnline(Integer online) { this.online = online; }

        public String getJoinDate() { return joinDate; }
        public void setJoinDate(String joinDate) { this.joinDate = joinDate; }

        public String getLastLogin() { return lastLogin; }
        public void setLastLogin(String lastLogin) { this.lastLogin = lastLogin; }

        public Integer getDp() { return dp; }
        public void setDp(Integer dp) { this.dp = dp; }

        public Integer getVp() { return vp; }
        public void setVp(Integer vp) { this.vp = vp; }
    }
}
