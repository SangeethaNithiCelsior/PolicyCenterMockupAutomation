package com.example.automationagent;

public class FrameworkStyle {

    private String loginPageUrl;
    private String usernameLocator;
    private String passwordLocator;
    private String loginButtonLocator;
    private String expectedDashboardUrl;
    private String packageName = "com.example.tests";

    public String getLoginPageUrl() {
        return loginPageUrl;
    }

    public void setLoginPageUrl(String loginPageUrl) {
        this.loginPageUrl = loginPageUrl;
    }

    public String getUsernameLocator() {
        return usernameLocator;
    }

    public void setUsernameLocator(String usernameLocator) {
        this.usernameLocator = usernameLocator;
    }

    public String getPasswordLocator() {
        return passwordLocator;
    }

    public void setPasswordLocator(String passwordLocator) {
        this.passwordLocator = passwordLocator;
    }

    public String getLoginButtonLocator() {
        return loginButtonLocator;
    }

    public void setLoginButtonLocator(String loginButtonLocator) {
        this.loginButtonLocator = loginButtonLocator;
    }

    public String getExpectedDashboardUrl() {
        return expectedDashboardUrl;
    }

    public void setExpectedDashboardUrl(String expectedDashboardUrl) {
        this.expectedDashboardUrl = expectedDashboardUrl;
    }

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    public boolean hasLoginPageUrl() {
        return loginPageUrl != null && !loginPageUrl.isEmpty();
    }

    public boolean hasLoginLocators() {
        return usernameLocator != null && passwordLocator != null && loginButtonLocator != null;
    }

    public boolean hasExpectedDashboardUrl() {
        return expectedDashboardUrl != null && !expectedDashboardUrl.isEmpty();
    }
}
