package Banking.Flowable_BPMN.Project.controllers;

import Banking.Flowable_BPMN.Project.Dto.*;
import Banking.Flowable_BPMN.Project.services.AgentService;
import Banking.Flowable_BPMN.Project.services.TaskSseEmitterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;


@Slf4j
@RestController
@RequestMapping("/api/agents")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;
    private final TaskSseEmitterService taskSseEmitterService;

    @GetMapping("/l1/tasks")
    public ResponseEntity<List<AgentTaskDto>> getL1Tasks(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(agentService.listTasksByGroup(page,size,"agents-l1"));
    }

    @PostMapping("/l1/tasks/seen")
    public ResponseEntity<Void> markTasksAsSeen(@RequestParam String agentId) {
        taskSseEmitterService.markAllSeen(agentId);
        return ResponseEntity.ok().build();
    }

    @GetMapping(value = "/l1/tasks/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamL1Tasks(@RequestParam String agentId) {
        SseEmitter emitter = taskSseEmitterService.subscribe(agentId);

        try {
            int count = taskSseEmitterService.getUnseenCount(agentId);
            emitter.send(SseEmitter.event()
                    .name("init")
                    .data(Map.of("unseenCount", count)));
        } catch (IOException ignored) {}

        return emitter;
    }


    @GetMapping("/l2/tasks")
    public ResponseEntity<List<AgentTaskDto>> getL2Tasks(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(agentService.listTasksByGroup(page,size,"agents-l2"));
    }

    @GetMapping("/l3/tasks")
    public ResponseEntity<List<AgentTaskDto>> getL3Tasks(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(agentService.listTasksByGroup(page,size,"agents-l3"));
    }

    @PostMapping("/l1/tasks/{taskId}/claim")
    public ResponseEntity<String> claimL1(@PathVariable String taskId, @RequestBody AgentId agentId) {
        return ResponseEntity.ok(agentService.claimTask(taskId,agentId.agentId(),"agents-l1"));
    }

    @PostMapping("/l2/tasks/{taskId}/claim")
    public ResponseEntity<String> claimL2(@PathVariable String taskId, @RequestBody AgentId agentId) {
        return ResponseEntity.ok(agentService.claimTask(taskId,agentId.agentId(),"agents-l2"));
    }

    @PostMapping("/l3/tasks/{taskId}/claim")
    public ResponseEntity<String> claimL3(@PathVariable String taskId, @RequestBody AgentId agentId) {
        return ResponseEntity.ok(agentService.claimTask(taskId,agentId.agentId(),"agents-l3"));
    }

    @GetMapping("/{agentId}/tasks")
    public ResponseEntity<List<AgentTaskDto>> getAssignedAgentTasks(@PathVariable String agentId,@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(agentService.getAssignedTasks(agentId,page,size));
    }

    @GetMapping("/{agentId}/Completedtasks")
    public ResponseEntity<List<AgentTaskDto>> getCompletedAgentTasks(@PathVariable String agentId,@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(agentService.getCompletedTasks(agentId,page,size));
    }

    @PostMapping("/l1/tasks/{taskId}/complete")
    public ResponseEntity<String> completeL1(@PathVariable String taskId, @RequestBody TaskCompleteDto body) {
        return ResponseEntity.ok(agentService.completeAgentTask(taskId,body,"agents-l1"));
    }

    @PostMapping("/l2/tasks/{taskId}/complete")
    public ResponseEntity<String> completeL2(@PathVariable String taskId, @RequestBody TaskCompleteDto body) {
        return ResponseEntity.ok(agentService.completeAgentTask(taskId,body,"agents-l2"));
    }

    @PostMapping("/l3/tasks/{taskId}/complete")
    public ResponseEntity<String> completeL3(@PathVariable String taskId, @RequestBody TaskCompleteDto body) {
        return ResponseEntity.ok(agentService.completeAgentTask(taskId,body,"agents-l3"));
    }
}