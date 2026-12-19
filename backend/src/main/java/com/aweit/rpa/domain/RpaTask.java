package com.aweit.rpa.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 一個排程任務：要用哪個機器人、多久跑一次、失敗重試幾次 */
@Entity
@Table(name = "rpa_task")
public class RpaTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private RobotType robotType;

    /** 機器人要操作的網站 */
    private String targetUrl;

    private String username;

    /** 示範用途直接存明文；正式環境應改放密碼管理工具或加密 */
    private String password;

    /** Spring cron（秒 分 時 日 月 週） */
    @Column(nullable = false, length = 100)
    private String cron;

    private boolean enabled;

    private int maxRetries;

    /** 同樣的工作由人工做一次大約要幾分鐘，用來估算省下的工時 */
    private int manualMinutesPerRun;

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public RobotType getRobotType() {
        return robotType;
    }

    public void setRobotType(RobotType robotType) {
        this.robotType = robotType;
    }

    public String getTargetUrl() {
        return targetUrl;
    }

    public void setTargetUrl(String targetUrl) {
        this.targetUrl = targetUrl;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getCron() {
        return cron;
    }

    public void setCron(String cron) {
        this.cron = cron;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    public int getManualMinutesPerRun() {
        return manualMinutesPerRun;
    }

    public void setManualMinutesPerRun(int manualMinutesPerRun) {
        this.manualMinutesPerRun = manualMinutesPerRun;
    }
}
