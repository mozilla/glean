# Purposes YAML Registry Format

A _collection purpose_ is a named group of pings sharing the same user-facing controls and one upload destination.
The purposes of an application are defined in YAML files which follow
the [`purposes.yaml` JSON schema](https://mozilla.github.io/glean_parser/purposes-yaml.html).

These files must be parsed by [`glean_parser`](https://pypi.org/project/glean-parser/) at build time,
together with the application's `pings.yaml` files.

Most products do not need this file.
See ["Collection purposes"](../../user/pings/collection-purposes.md) for when a product needs one.

{{#include ../../../shared/blockquote-info.html}}

## Note on the naming of these files

> Although we refer to purpose definitions YAML files as `purposes.yaml` throughout Glean documentation
> this files may be named whatever makes the most sense for each project.

## File structure

```yaml
---
# Schema
$schema: moz://mozilla.org/schemas/glean/purposes/1-0-0

# Name
telemetry:
  # Purpose parameters
  description: Technical and interaction data. The default purpose.
  collection_toggles:
    - datareporting.healthreport.uploadEnabled
  endpoint: telemetry
  default: true

sponsored-content:
  description: Engagement with sponsored content.
  collection_toggles:
    - browser.urlbar.suggest.quicksuggest.sponsored
    - browser.newtabpage.activity-stream.showSponsored
  endpoint: service-data

onboarding-opt-out:
  description: Reports that a user declined telemetry during onboarding. Sent once.
  collection_toggles: []
  endpoint: telemetry
```

## Schema

Declaring the schema at the top of a purpose definitions file is required,
as it is what indicates that the current file is a purpose definitions file.

## Name

Purpose names are the top-level keys on purpose definitions files.
One single definition file may contain multiple purpose declarations.

Purpose names are limited to lowercase letters from the [ISO basic Latin alphabet](https://en.wikipedia.org/wiki/ISO_basic_Latin_alphabet),
digits and hyphens and a maximum of 30 characters.
Each name may be defined only once across all the files given to `glean_parser`.

## Membership

A purpose does not list its pings.
A ping names its purpose in its own definition, using [`metadata.collection_purpose`](./pings.md#collection_purpose),
and a ping naming no purpose belongs to the default purpose.

The pings of every purpose other than the default one can be listed with the `glean_parser purposes` command:

```bash
$ glean_parser purposes purposes.yaml pings.yaml --output purposes-membership.yaml
```

```yaml
---
onboarding-opt-out:
  - onboarding-opt-out
sponsored-content:
  - quick-suggest
  - quick-suggest-deletion-request
```

The pings of the default purpose are never listed, so adding an ordinary ping does not change the output.
The output is meant to be committed to the repository,
so that placing a ping outside the default purpose shows up as a change to a tracked file.
Pass `--check` instead of `--output` to fail when the committed file no longer matches the definitions:

```bash
$ glean_parser purposes purposes.yaml pings.yaml --check purposes-membership.yaml
```

## Purpose parameters

### Required parameters

#### `description`

A textual description of what is collected for this purpose.

#### `collection_toggles`

The list of user-facing controls that govern collection for this purpose, such as the names of preferences.
A purpose spanning several surfaces lists the control of each.
The list is documentation and is not validated against the product.

Use an empty list (`[]`) for a purpose whose control is not a setting of the product,
and say what governs it in the `description`.
This has to be stated explicitly, so that no purpose is left without a control by omission.

#### `endpoint`

The name of the upload destination for the pings of this purpose.
Endpoint names follow the same rules as purpose names.

The endpoint is independent of the control.
A purpose other than the default one may name the same endpoint as the default purpose.

### Optional parameters

#### `default`

_default: `false`_

When `true`, every ping that does not name a purpose belongs to this purpose,
and its pings follow the [collection enabled](../general/toggling-collection-status.md) flag.
The pings of every other purpose do not follow it.

Exactly one purpose must be the default.
