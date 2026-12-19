package com.aweit.rpa.web;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aweit.rpa.config.RpaProperties;
import com.aweit.rpa.domain.RunStatus;
import com.aweit.rpa.repository.RpaTaskRepository;
import com.aweit.rpa.repository.SupplierOrderRepository;
import com.aweit.rpa.repository.TaskRunRepository;
import com.aweit.rpa.web.Views.DashboardView;
import com.aweit.rpa.web.Views.OrderView;

@RestController
@RequestMapping("/api")
public class DashboardController {

    private final TaskRunRepository runRepository;
    private final RpaTaskRepository taskRepository;
    private final SupplierOrderRepository orderRepository;
    private final RpaProperties properties;

    public DashboardController(TaskRunRepository runRepository, RpaTaskRepository taskRepository,
            SupplierOrderRepository orderRepository, RpaProperties properties) {
        this.runRepository = runRepository;
        this.taskRepository = taskRepository;
        this.orderRepository = orderRepository;
        this.properties = properties;
    }

    @GetMapping("/dashboard")
    public DashboardView dashboard() {
        long success = runRepository.countByStatus(RunStatus.SUCCESS);
        long failed = runRepository.countByStatus(RunStatus.FAILED);
        long finished = success + failed;
        long today = runRepository.countByStartedAtAfter(
                LocalDate.now(properties.zone()).atStartOfDay(properties.zone()).toInstant());
        long activeTasks = taskRepository.findAll().stream().filter(t -> t.isEnabled()).count();
        return new DashboardView(runRepository.count(), success, failed,
                finished == 0 ? 0 : (double) success / finished, today, orderRepository.count(),
                runRepository.sumManualMinutes(RunStatus.SUCCESS), activeTasks);
    }

    @GetMapping("/orders")
    public List<OrderView> orders(@RequestParam(defaultValue = "200") int limit) {
        return orderRepository.findAllByOrderByIdDesc(PageRequest.of(0, Math.min(Math.max(limit, 1), 500)))
                .stream().map(OrderView::of).toList();
    }
}
