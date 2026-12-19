package com.aweit.rpa.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.aweit.rpa.domain.RpaTask;
import com.aweit.rpa.domain.RunTrigger;
import com.aweit.rpa.repository.RpaTaskRepository;
import com.aweit.rpa.repository.TaskRunRepository;
import com.aweit.rpa.service.TaskRunner;
import com.aweit.rpa.service.TaskScheduleService;
import com.aweit.rpa.web.Views.RunView;
import com.aweit.rpa.web.Views.TaskView;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final RpaTaskRepository taskRepository;
    private final TaskRunRepository runRepository;
    private final TaskRunner taskRunner;
    private final TaskScheduleService scheduleService;

    public TaskController(RpaTaskRepository taskRepository, TaskRunRepository runRepository, TaskRunner taskRunner,
            TaskScheduleService scheduleService) {
        this.taskRepository = taskRepository;
        this.runRepository = runRepository;
        this.taskRunner = taskRunner;
        this.scheduleService = scheduleService;
    }

    @GetMapping
    public List<TaskView> list() {
        return taskRepository.findAll().stream().map(this::toView).toList();
    }

    @PutMapping("/{id}")
    @Transactional
    public TaskView update(@PathVariable Long id, @Valid @RequestBody UpdateTaskRequest request) {
        if (!CronExpression.isValidExpression(request.cron())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cron 格式不正確：" + request.cron());
        }
        RpaTask task = taskRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "找不到任務 " + id));
        task.setCron(request.cron().trim());
        task.setEnabled(request.enabled());
        task.setMaxRetries(request.maxRetries());
        scheduleService.reschedule(task);
        return toView(task);
    }

    @PostMapping("/{id}/run")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public RunView run(@PathVariable Long id) {
        return RunView.of(taskRunner.start(id, RunTrigger.MANUAL));
    }

    private TaskView toView(RpaTask task) {
        return TaskView.of(task, taskRunner.isRunning(task.getId()), scheduleService.nextRunAt(task),
                runRepository.findFirstByTaskIdOrderByIdDesc(task.getId()).orElse(null));
    }

    public record UpdateTaskRequest(@NotBlank String cron, boolean enabled, @Min(0) @Max(5) int maxRetries) {
    }
}
