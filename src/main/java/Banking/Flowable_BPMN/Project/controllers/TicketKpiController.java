package Banking.Flowable_BPMN.Project.controllers;

import Banking.Flowable_BPMN.Project.Dto.PriorityKpiDto;
import Banking.Flowable_BPMN.Project.Dto.TicketKpiDto;
import Banking.Flowable_BPMN.Project.services.KpiSseEmitterService;
import Banking.Flowable_BPMN.Project.services.TicketKpiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@RestController
@RequestMapping("/api/kpi/tickets")
@RequiredArgsConstructor
@Slf4j
public class TicketKpiController {

    private final TicketKpiService kpiService;
    private final KpiSseEmitterService kpiSseEmitterService;

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestParam(defaultValue = "month") String period) {
        validatePeriod(period);

        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);
        kpiSseEmitterService.addEmitter(period, emitter);

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            try {
                emit(emitter, period);

                while (!Thread.currentThread().isInterrupted()) {
                    Thread.sleep(30_000);
                    emit(emitter, period);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException e) {
                log.warn("[KPI-SSE] Connexion fermée : {}", e.getMessage());
                emitter.completeWithError(e);
            } finally {
                emitter.complete();
                executor.shutdown();
            }
        });

        emitter.onCompletion(executor::shutdownNow);
        emitter.onTimeout(executor::shutdownNow);
        emitter.onError(ex -> executor.shutdownNow());

        return emitter;
    }


    private static final Set<String> VALID_STATUSES = Set.of("OPEN", "IN_PROGRESS", "CLOSED");

    @GetMapping(value = "/stream/status", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamStatus(
            @RequestParam String status,
            @RequestParam(defaultValue = "month") String period) {

        if (!VALID_STATUSES.contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "status doit être : OPEN | IN_PROGRESS | CLOSED");
        }
        validatePeriod(period);

        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);
        kpiSseEmitterService.addStatusEmitter(status, period, emitter); // ← period ajouté

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            try {
                emitStatus(emitter, status, period);
                while (!Thread.currentThread().isInterrupted()) {
                    Thread.sleep(30_000);
                    emitStatus(emitter, status, period);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException e) {
                log.warn("[STATUS-SSE] Connexion fermée : {}", e.getMessage());
                emitter.completeWithError(e);
            } finally {
                emitter.complete();
                executor.shutdown();
            }
        });

        emitter.onCompletion(executor::shutdownNow);
        emitter.onTimeout(executor::shutdownNow);
        emitter.onError(ex -> executor.shutdownNow());

        return emitter;
    }

    @GetMapping(value = "/priority/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamPriorityKpi() {

        SseEmitter emitter = new SseEmitter(0L);

        try {
            emitter.send(SseEmitter.event()
                    .name("priority-kpi")
                    .data(kpiService.getPriorityKpi())
                    .reconnectTime(5_000));
        } catch (Exception e) {
            emitter.completeWithError(e);
            return emitter;
        }

        kpiSseEmitterService.addPriorityEmitter(emitter);
        return emitter;
    }

    private void emitStatus(SseEmitter emitter, String status, String period) throws IOException {
        long count = kpiService.countByStatusAndPeriod(status, period);
        emitter.send(SseEmitter.event()
                .name("status-kpi")
                .data(Map.of("status", status, "period", period, "count", count))
                .reconnectTime(5_000));
    }

    @GetMapping
    public ResponseEntity<TicketKpiDto> snapshot(
            @RequestParam(defaultValue = "month") String period) {

        validatePeriod(period);
        return ResponseEntity.ok(kpiService.getTicketKpi(period));
    }


    private void emit(SseEmitter emitter, String period) throws IOException {
        TicketKpiDto data = kpiService.getTicketKpi(period);
        emitter.send(
                SseEmitter.event()
                        .name("ticket-kpi")
                        .data(data)
                        .reconnectTime(5_000)
        );
    }

    private void validatePeriod(String period) {
        if (!Set.of("day", "week", "month", "year").contains(period)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "period doit être : day | week | month | year"
            );
        }
    }


}