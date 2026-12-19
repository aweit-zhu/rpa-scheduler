package com.aweit.rpa.robot;

import com.aweit.rpa.domain.RobotType;
import com.aweit.rpa.domain.RpaTask;

/** 每一種自動化工作實作一個 Robot；新增情境時只要再寫一個實作 */
public interface Robot {

    RobotType type();

    /**
     * 執行一次。成功就回傳結果，失敗直接丟出例外，由 {@link com.aweit.rpa.service.TaskRunner} 負責重試與記錄。
     */
    RobotResult run(RpaTask task, RobotSession session, Long runId) throws Exception;
}
