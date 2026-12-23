# Collection purposes

Most data a product collects with Glean is governed by one control:
[collection is enabled or it is not](../../reference/general/toggling-collection-status.md).
Some products also collect a small amount of data that is governed by a different control
and has to keep working when that one is turned off.
Examples are a ping reporting engagement with a feature that has its own data collection setting,
or a deletion request for an identifier that is not tied to the Glean client id.

A _collection purpose_ gives each such group of pings a name,
and declares in one place which control governs it and where its data is uploaded.

## When a product needs a purpose

A product needs a `purposes.yaml` file as soon as one of its pings must not follow the collection enabled flag.
A product whose pings all follow that flag does not need one, and nothing changes for it.

Add a new purpose, rather than a ping to an existing one, when the data is governed by a control no existing purpose declares.
Pings governed by the same control and uploaded to the same destination share a purpose.
A purpose's deletion request ping names that purpose like any other ping.

Ordinary pings never name a purpose.
A ping naming no purpose belongs to the default purpose and follows the collection enabled flag,
so forgetting to name one costs a collection its exemption instead of sending data that should not be sent.

## Defining purposes

Purposes are defined in a [`purposes.yaml` file](../../reference/yaml/purposes.md),
passed to `glean_parser` together with the `pings.yaml` files:

```YAML
$schema: moz://mozilla.org/schemas/glean/purposes/1-0-0

telemetry:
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
```

A ping then names its purpose in its [`metadata`](../../reference/yaml/pings.md#collection_purpose):

```YAML
$schema: moz://mozilla.org/schemas/glean/pings/2-0-0

quick-suggest:
  description: >
    Engagement with a sponsored suggestion.
  metadata:
    collection_purpose: sponsored-content
  include_client_id: false
  notification_emails:
    - CHANGE-ME@example.com
  bugs:
    - http://bugzilla.mozilla.org/123456789/
  data_reviews:
    - http://example.com/path/to/data-review
```

A ping of a purpose other than the default one is disabled until the application enables it.
Call [`setEnabled`](../../reference/pings/index.md#setenabled) when the control declared for its purpose allows collection,
and again when it no longer does.

## Reviewing changes to purposes

Placing a ping outside the default purpose changes what a product collects when the user has turned collection off.
The `glean_parser purposes` command lists the pings of every purpose other than the default one.
Commit its output and check it in CI, so that such a change shows up in a tracked file that can require its own review.
See [Membership](../../reference/yaml/purposes.md#membership) for how to generate and check it.

Because the pings of the default purpose are never listed, ordinary additions leave that file untouched.

## Migrating from `follows_collection_enabled`

`metadata.collection_purpose` replaces `metadata.follows_collection_enabled`, which is deprecated.
`glean_parser` warns about a ping that still sets it (`FOLLOWS_COLLECTION_ENABLED_DEPRECATED`),
and rejects a ping that sets both.

To migrate a ping that sets `follows_collection_enabled: false`:

1. Add a `purposes.yaml` file with a default purpose, if the product has none.
2. Find the purpose declaring the control that governs the ping, or add one.
3. Replace `follows_collection_enabled: false` with `collection_purpose: <name>` in the ping's `metadata`.

The generated code and the behavior of the ping do not change.
A ping that sets `follows_collection_enabled: true` only needs the key removed.
