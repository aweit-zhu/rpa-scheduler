package com.aweit.rpa.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class TaskAlreadyRunningException extends RuntimeException {

    public TaskAlreadyRunningException(String taskName) {
        super("「" + taskName + "」正在執行中，請等這次執行完成");
    }
}
