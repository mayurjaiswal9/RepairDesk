package com.acetelecom.repairdesk.feature.notification.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.acetelecom.repairdesk.feature.company.CompanyContext;
import com.acetelecom.repairdesk.feature.notification.domain.AlertCategory;
import com.acetelecom.repairdesk.feature.notification.domain.Notification;
import com.acetelecom.repairdesk.feature.notification.domain.NotificationEvent;
import com.acetelecom.repairdesk.feature.customerportal.domain.CustomerPortalSettings;
import com.acetelecom.repairdesk.feature.customerportal.repository.CustomerPortalSettingsRepository;
import com.acetelecom.repairdesk.feature.notification.domain.NotificationRule;
import com.acetelecom.repairdesk.feature.user.domain.Role;
import com.acetelecom.repairdesk.feature.user.domain.User;
import com.acetelecom.repairdesk.feature.user.repository.UserRepository;

@Service
public class NotificationDispatcher {

    private static final Logger log = LoggerFactory.getLogger(NotificationDispatcher.class);

    private final NotificationRuleService rules;
    private final NotificationService inbox;
    private final UserRepository userRepo;
    private final PhonePushSender phone;
    private final DesktopPushSender desktop;
    private final CustomerPortalSettingsRepository portalSettings;
    private final UserAlertPreferenceService preferences;

    public NotificationDispatcher(NotificationRuleService rules, NotificationService inbox,
            UserRepository userRepo, PhonePushSender phone, DesktopPushSender desktop,
            CustomerPortalSettingsRepository portalSettings, UserAlertPreferenceService preferences) {
        this.rules = rules;
        this.inbox = inbox;
        this.userRepo = userRepo;
        this.phone = phone;
        this.desktop = desktop;
        this.portalSettings = portalSettings;
        this.preferences = preferences;
    }

    public void publish(NotificationEvent event, NotificationContext ctx) {
        NotificationContext context = ctx == null ? NotificationContext.create() : ctx;
        UUID companyId = companyOf(context);
        if (companyId == null) {
            return;
        }
        NotificationRule rule = rules.require(companyId, event);
        if (!rule.isEnabled()) {
            return;
        }
        String message = render(rule.getMessageTemplate(), context);
        if (message.isBlank()) {
            return;
        }
        AlertCategory category = AlertCategory.of(event, context.staffCreated());
        List<User> audience = recipients(rule, context, companyId, event);
        Set<UUID> audienceIds = new HashSet<>();
        List<Pending> pending = new ArrayList<>();
        for (User recipient : audience) {
            audienceIds.add(recipient.getId());
            String notificationId = null;
            if (rule.isChannelInApp() || rule.isChannelDesktop()) {
                Notification saved = inbox.send(recipient.getId(), event.name(), message,
                        context.reference(), context.relatedType(), context.relatedId());
                notificationId = saved.getId() == null ? null : saved.getId().toString();
            }
            boolean phoneOn = phoneFor(recipient, category, rule.isChannelPhone());
            if (phoneOn || rule.isChannelDesktop()) {
                pending.add(new Pending(recipient.getId(), notificationId, message,
                        phoneOn, rule.isChannelDesktop()));
            }
        }
        copyToOffice(event, context, companyId, category, message, audienceIds, pending);
        if (pending.isEmpty()) {
            return;
        }
        String path = DesktopPushSender.pathFor(context.relatedType(), context.relatedId());
        Map<String, String> data = data(event, context);
        Runnable deliver = () -> {
            for (Pending item : pending) {
                try {
                    if (item.phone()) {
                        phone.send(item.userId(), "Ace Smart Care", item.message(), data);
                    }
                    if (item.desktop()) {
                        desktop.send(item.userId(), "RepairDesk", item.message(), path, item.notificationId());
                    }
                } catch (RuntimeException ex) {
                    log.warn("Alert delivery failed");
                }
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deliver.run();
                }
            });
        } else {
            deliver.run();
        }
    }

    private boolean phoneFor(User recipient, AlertCategory category, boolean rulePhone) {
        if (recipient.getRole() != Role.ADMIN && recipient.getRole() != Role.STAFF) {
            return rulePhone;
        }
        return category != null && preferences.pushEnabled(recipient.getId(), category);
    }

    /**
     * Admin and staff who switched a category on get a phone popup even when the
     * shop rule only tells the customer or the technician. Their inbox gets the
     * same line so the bell matches the popup.
     */
    private void copyToOffice(NotificationEvent event, NotificationContext context, UUID companyId,
            AlertCategory category, String shopMessage, Set<UUID> audienceIds, List<Pending> pending) {
        if (category == null) {
            return;
        }
        String message = officeCopy(event, context);
        if (message.isBlank()) {
            message = shopMessage;
        }
        if (message == null || message.isBlank()) {
            return;
        }
        for (User person : officeUsers(companyId)) {
            if (person.getId() == null || audienceIds.contains(person.getId())) {
                continue;
            }
            if (!preferences.pushEnabled(person.getId(), category)) {
                continue;
            }
            Notification saved = inbox.send(person.getId(), event.name(), message,
                    context.reference(), context.relatedType(), context.relatedId());
            String notificationId = saved.getId() == null ? null : saved.getId().toString();
            pending.add(new Pending(person.getId(), notificationId, message, true, false));
        }
    }

    private List<User> officeUsers(UUID companyId) {
        List<User> people = new ArrayList<>();
        collectOffice(people, companyId, userRepo.findActiveByRole(Role.ADMIN));
        collectOffice(people, companyId, userRepo.findActiveByRole(Role.STAFF));
        return people;
    }

    private static void collectOffice(List<User> people, UUID companyId, List<User> found) {
        if (found == null) {
            return;
        }
        for (User user : found) {
            if (user == null || user.getId() == null || !user.isActive()) {
                continue;
            }
            if (user.getRole() != Role.ADMIN && user.getRole() != Role.STAFF) {
                continue;
            }
            if (user.getCompanyId() != null && !companyId.equals(user.getCompanyId())) {
                continue;
            }
            people.add(user);
        }
    }

    private static String officeCopy(NotificationEvent event, NotificationContext ctx) {
        String reference = empty(ctx.reference());
        return switch (event) {
            case JOB_ASSIGNED -> "Job " + reference + " was assigned to a technician.";
            case TECHNICIAN_ON_THE_WAY -> "A technician started travel for " + reference + ".";
            case JOB_COMPLETED -> "A technician completed " + reference + ".";
            case TRAVEL_ENDED -> "Travel for " + reference + " was ended after 2.5 hours.";
            default -> "";
        };
    }

    private UUID companyOf(NotificationContext ctx) {
        if (CompanyContext.get() != null) {
            return CompanyContext.get();
        }
        UUID personId = ctx.technicianId() != null ? ctx.technicianId() : ctx.customerId();
        if (personId == null) {
            return null;
        }
        return userRepo.findById(personId).map(User::getCompanyId).orElse(null);
    }

    private List<User> recipients(NotificationRule rule, NotificationContext ctx,
            UUID companyId, NotificationEvent event) {
        Map<UUID, User> people = new LinkedHashMap<>();
        if (rule.isNotifyCustomer() && customerNoticeAllowed(companyId, event)) {
            add(people, ctx.customerId());
        }
        if (rule.isNotifyTechnician()) {
            add(people, ctx.technicianId());
        }
        if (rule.isNotifyStaff()) {
            addRole(people, Role.STAFF);
        }
        if (rule.isNotifyAdmin()) {
            addRole(people, Role.ADMIN);
        }
        if (rule.getExtraUserIds() != null) {
            for (UUID extra : rule.getExtraUserIds()) {
                add(people, extra);
            }
        }
        return List.copyOf(people.values());
    }

    private boolean customerNoticeAllowed(UUID companyId, NotificationEvent event) {
        java.util.Optional<CustomerPortalSettings> found = portalSettings.findByCompanyId(companyId);
        if (found == null || found.isEmpty()) {
            return true;
        }
        return found.get().allowsCustomerNotice(event);
    }

    private void addRole(Map<UUID, User> people, Role role) {
        for (User user : userRepo.findActiveByRole(role)) {
            if (user.isActive()) {
                people.putIfAbsent(user.getId(), user);
            }
        }
    }

    private void add(Map<UUID, User> people, UUID userId) {
        if (userId == null || people.containsKey(userId)) {
            return;
        }
        userRepo.findById(userId).filter(User::isActive).ifPresent(user -> people.put(user.getId(), user));
    }

    static String render(String template, NotificationContext ctx) {
        String text = template == null ? "" : template;
        text = text.replace("{reference}", empty(ctx.reference()));
        text = text.replace("{date}", empty(ctx.date()));
        text = text.replace("{time}", empty(ctx.time()));
        text = text.replace("{reason}", empty(ctx.reason()));
        text = text.replace("{message}", empty(ctx.detail()));
        text = text.replace("{when}", empty(ctx.when()));
        return text.trim();
    }

    private static Map<String, String> data(NotificationEvent event, NotificationContext ctx) {
        Map<String, String> data = new LinkedHashMap<>();
        data.put("type", event.name());
        data.put("relatedType", empty(ctx.relatedType()));
        data.put("relatedId", ctx.relatedId() == null ? "" : ctx.relatedId().toString());
        data.put("reference", empty(ctx.reference()));
        return data;
    }

    private static String empty(String value) {
        return value == null ? "" : value;
    }

    private record Pending(UUID userId, String notificationId, String message, boolean phone, boolean desktop) {
    }
}
