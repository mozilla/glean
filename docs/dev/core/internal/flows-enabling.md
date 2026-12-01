# Enabling and disabling flows

This page describes how glean-core decides whether a [flow](../../../book/user/flows/index.md)
instance opens, and how the controls that can switch a flow, or the events it is made of, on and
off interact. For the user-facing behavior, see the
[`flows_enabled` Server Knob](../../../book/user/server-knobs/other/flows-enabled.md) in the
Glean book.

## The one decision point

Whether a flow is enabled is checked in exactly one place: when an entry event (one in the flow's
`starts_on`) is recorded and would open a new instance. It is never checked when an instance is
tagging events or closing, so switching a flow off never cuts short an instance that is already
open. (Disabling upload does, but by discarding all flow state, not by consulting the flow's
setting.)

Recording an entry event passes through these checks in order. The first is not flow-specific: it
decides whether the event is recorded at all, and an event that isn't recorded can't open
anything.

```mermaid
flowchart TD
    A["Entry event recorded<br/>(EventMetric::record_sync)"] --> B
    B{"should_record()<br/>event not disabled<br/>(metrics_enabled or disabled),<br/>session not sampled out?"}
    B -->|no| X1["Event not recorded.<br/>Nothing opens."]
    B -->|yes| C
    C{"flows::lookup<br/>upload enabled, event in_session,<br/>and a session active?"}
    C -->|no| X2["No flow handling.<br/>Nothing opens or is tagged."]
    C -->|yes| D["flows::close_expired_for_event<br/>close timed-out instances"]
    D --> E
    E{"flows::open_instances<br/>flow already has an<br/>open instance?"}
    E -->|yes| X3["Existing instance continues.<br/>Event is tagged with it."]
    E -->|no| F
    F{"flows_enabled has<br/>a key for this flow?"}
    F -->|yes| G{"its value"}
    F -->|no| H{"!disabled<br/>from flows.yaml"}
    G -->|true| O["Instance opens.<br/>Entry event is tagged with it."]
    G -->|false| X4["Nothing opens.<br/>Event recorded untagged."]
    H -->|true| O
    H -->|false| X4
```

This happens once per flow the event starts, so one event can open some flows and not others.

## The controls

| Control | Where it acts | Effect on a flow |
| ------- | ------------- | ---------------- |
| `disabled` in `flows.yaml` | `open_instances` | The flow's default. Used only when `flows_enabled` has no key for the flow. |
| `flows_enabled` Server Knob | `open_instances` | Overrides `disabled` in either direction. Stops or allows *new* instances. An open instance runs to its normal end. |
| `metrics_enabled` Server Knob, or `disabled` on the event | `should_record()` | The event isn't recorded. On an entry event, the flow can't open. On an exit event, it can't close with `reason: exit`, so instances end as `timeout` or `session_end`. Applying such a configuration currently only logs a warning (`apply_server_knobs_config`). |
| Session sampling | `should_record()` | A sampled-out session records no in-session events, so no instance opens in it. |
| No active session | `flows::lookup` | An entry event recorded between sessions opens nothing. |
| Upload disabled | `set_upload_enabled`, and `flows::lookup` | Disabling upload resets the flow state (`FlowState::default()`), discarding open instances without a `glean.flow_end`. While upload stays disabled, `flows::lookup` skips flow handling entirely, so no instance opens, and the event database drops the event itself. |

`flows_enabled` is the only control meant for switching a flow off. The event-level controls break
the flow's boundaries instead, which in the data looks like a funnel being abandoned.

## How `flows_enabled` is applied

`apply_server_knobs_config` merges `flows_enabled` into the current remote settings configuration
key by key, as it does `metrics_enabled` and `pings_enabled`. A later configuration overrides the
value for any flow it names. Omitting a flow from a later configuration doesn't reset it.

Nothing is evaluated when the configuration is applied: the value is read the next time an entry
event for that flow would open an instance. As a result:

- Switching a flow off takes full effect once its one open instance (if any) ends, which is
  bounded by its `auto_close_timeout` or the end of its session.
- Switching a flow on takes effect at its next entry event.
- A key that names no registered flow is never looked up, so it's silently ignored.
