package Banking.Flowable_BPMN.Project.controllers;


import Banking.Flowable_BPMN.Project.Dto.AgentId;
import Banking.Flowable_BPMN.Project.Dto.SupervisorDecisionDto;
import Banking.Flowable_BPMN.Project.Dto.SupervisorTaskDto;
import Banking.Flowable_BPMN.Project.services.SupervisorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/supervisor")
@RequiredArgsConstructor
public class SupervisorController {

    private final SupervisorService supervisorService;

    @GetMapping("/tasks")
    public ResponseEntity<List<SupervisorTaskDto>> getTasks(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(supervisorService.getTasks(page, size));
    }

    @GetMapping("/{agentId}/tasks")
    public ResponseEntity<List<SupervisorTaskDto>> getAssignedAgentTasks(@PathVariable String agentId, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(supervisorService.getAssignedTasks(agentId,page,size));
    }

    @GetMapping("/{agentId}/Completedtasks")
    public ResponseEntity<List<SupervisorTaskDto>> getCompletedAgentTasks(@PathVariable String agentId,@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(supervisorService.getCompletedTasks(agentId,page,size));
    }

    @PostMapping("/tasks/{taskId}/claim")
    public ResponseEntity<String> claim(@PathVariable String taskId, @RequestBody AgentId agentId) {
        return ResponseEntity.ok(supervisorService.claimTask(taskId, agentId.agentId()));
    }

    @PostMapping("/tasks/{taskId}/complete")
    public ResponseEntity<String> complete(@PathVariable String taskId, @RequestBody SupervisorDecisionDto dto) {
        return ResponseEntity.ok(supervisorService.completeTask(taskId, dto));
    }
}