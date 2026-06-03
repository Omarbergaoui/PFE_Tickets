package Banking.Flowable_BPMN.Project.controllers;


import Banking.Flowable_BPMN.Project.Dto.AgentId;
import Banking.Flowable_BPMN.Project.Dto.ManagerTaskDto;
import Banking.Flowable_BPMN.Project.Dto.TaskCompleteDto;
import Banking.Flowable_BPMN.Project.services.ManagerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/manager")
@RequiredArgsConstructor
public class ManagerController {

    private final ManagerService managerService;

    @GetMapping("/tasks")
    public ResponseEntity<List<ManagerTaskDto>> getTasks(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(managerService.getTasks(page,size));
    }

    @GetMapping("/{agentId}/tasks")
    public ResponseEntity<List<ManagerTaskDto>> getAssignedManagerTasks(@PathVariable String agentId, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(managerService.getAssignedTasks(agentId,page,size));
    }

    @GetMapping("/{agentId}/Completedtasks")
    public ResponseEntity<List<ManagerTaskDto>> getCompletedAgentTasks(@PathVariable String agentId,@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(managerService.getCompletedTasks(agentId,page,size));
    }

    @PostMapping("/tasks/{taskId}/claim")
    public ResponseEntity<String> claim(@PathVariable String taskId, @RequestBody AgentId agentId) {
        return ResponseEntity.ok(managerService.claimTask(taskId, agentId.agentId()));
    }

    @PostMapping("/tasks/{taskId}/complete")
    public ResponseEntity<String> complete(@PathVariable String taskId, @RequestBody TaskCompleteDto dto) {
        return ResponseEntity.ok(managerService.completeTask(taskId, dto));
    }
}