package tn.wattwise.ms5.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.wattwise.ms5.dto.PlanRequest;
import tn.wattwise.ms5.exception.ConflictException;
import tn.wattwise.ms5.exception.NotFoundException;
import tn.wattwise.ms5.model.*;
import tn.wattwise.ms5.repository.PlanRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlanService {

    private final PlanRepository repository;
    private final NotificationService notifications;

    public EnergySavingPlan create(PlanRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new IllegalArgumentException("endDate must not be before startDate");
        }
        List<PlanAction> actions = new ArrayList<>(request.actions().stream()
                .map(a -> new PlanAction(UUID.randomUUID().toString(), a.description(), a.dueDate(), false))
                .toList());
        return repository.save(EnergySavingPlan.builder()
                .householdId(request.householdId()).title(request.title())
                .targetReductionPercent(request.targetReductionPercent())
                .startDate(request.startDate()).endDate(request.endDate())
                .status(PlanStatus.DRAFT)
                .actions(actions)
                .build());
    }

    public List<EnergySavingPlan> list(String householdId) {
        return repository.findByHouseholdId(householdId);
    }

    public EnergySavingPlan get(String id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Plan " + id + " not found"));
    }

    /** DRAFT -> ACTIVE -> COMPLETED. DRAFT and ACTIVE can be CANCELLED. */
    public EnergySavingPlan changeStatus(String id, PlanStatus target) {
        EnergySavingPlan plan = get(id);
        PlanStatus current = plan.getStatus();
        boolean allowed = switch (target) {
            case ACTIVE -> current == PlanStatus.DRAFT;
            case COMPLETED -> current == PlanStatus.ACTIVE;
            case CANCELLED -> current == PlanStatus.DRAFT || current == PlanStatus.ACTIVE;
            case DRAFT -> false;
        };
        if (!allowed) {
            throw new ConflictException("Cannot change a plan from " + current + " to " + target);
        }
        plan.setStatus(target);
        EnergySavingPlan saved = repository.save(plan);
        if (target == PlanStatus.ACTIVE) {
            notifications.notify(saved.getHouseholdId(), NotificationType.PLAN_REMINDER,
                    "Plan started", saved.getTitle(), "EnergySavingPlan", saved.getId());
        }
        return saved;
    }

    public EnergySavingPlan setActionDone(String planId, String actionId, boolean done) {
        EnergySavingPlan plan = get(planId);
        plan.getActions().stream()
                .filter(a -> a.getId().equals(actionId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Action " + actionId + " not found"))
                .setDone(done);
        return repository.save(plan);
    }

    public void delete(String id) {
        repository.delete(get(id));
    }
}
