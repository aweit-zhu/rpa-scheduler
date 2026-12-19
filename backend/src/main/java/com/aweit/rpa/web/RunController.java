package com.aweit.rpa.web;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.aweit.rpa.config.RpaProperties;
import com.aweit.rpa.domain.TaskRun;
import com.aweit.rpa.repository.TaskRunRepository;
import com.aweit.rpa.web.Views.RunDetail;
import com.aweit.rpa.web.Views.RunView;

@RestController
@RequestMapping("/api/runs")
public class RunController {

    private final TaskRunRepository runRepository;
    private final RpaProperties properties;

    public RunController(TaskRunRepository runRepository, RpaProperties properties) {
        this.runRepository = runRepository;
        this.properties = properties;
    }

    @GetMapping
    public List<RunView> list(@RequestParam(required = false) Long taskId,
            @RequestParam(defaultValue = "50") int limit) {
        PageRequest page = PageRequest.of(0, Math.min(Math.max(limit, 1), 200));
        List<TaskRun> runs = taskId == null
                ? runRepository.findAllByOrderByIdDesc(page)
                : runRepository.findByTaskIdOrderByIdDesc(taskId, page);
        return runs.stream().map(RunView::of).toList();
    }

    @GetMapping("/{id}")
    public RunDetail get(@PathVariable Long id) {
        return RunDetail.of(find(id));
    }

    @GetMapping("/{id}/screenshot")
    public ResponseEntity<byte[]> screenshot(@PathVariable Long id) throws IOException {
        TaskRun run = find(id);
        if (run.getScreenshotFile() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "這次執行沒有截圖");
        }
        Path file = properties.screenshotDir().resolve(run.getScreenshotFile()).normalize();
        if (!file.startsWith(properties.screenshotDir().normalize()) || !Files.exists(file)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "截圖檔案不存在");
        }
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(Files.readAllBytes(file));
    }

    private TaskRun find(Long id) {
        return runRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "找不到執行紀錄 " + id));
    }
}
