/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.telemetry.glean.private

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import mozilla.telemetry.glean.Glean
import mozilla.telemetry.glean.resetGlean
import mozilla.telemetry.glean.testing.ErrorType
import mozilla.telemetry.glean.testing.GleanTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LabeledMetricTypeTest {
    @get:Rule
    val gleanRule = GleanTestRule(ApplicationProvider.getApplicationContext())

    @Test
    fun `test labeled counter type`() {
        val counterMetric = CounterMetricType(
            CommonMetricData(
                disabled = false,
                category = "telemetry",
                lifetime = Lifetime.APPLICATION,
                name = "labeled_counter_metric",
                sendInPings = listOf("metrics"),
            ),
        )

        val labeledCounterMetric = LabeledMetricType<CounterMetricType>(
            CommonLabeledMetricData(
                cmd = CommonMetricData(
                    disabled = false,
                    category = "telemetry",
                    lifetime = Lifetime.APPLICATION,
                    name = "labeled_counter_metric",
                    sendInPings = listOf("metrics"),
                ),
            ),
            subMetric = counterMetric,
        )

        labeledCounterMetric["label1"].add(1u)
        labeledCounterMetric["label2"].add(2u)

        // Record a regular non-labeled counter. This isn't normally
        // possible with the generated code because the subMetric is private,
        // but it's useful to test here that it works.
        counterMetric.add(3u)

        assertEquals(1u, labeledCounterMetric["label1"].testGetValue())
        assertEquals(2u, labeledCounterMetric["label2"].testGetValue())
        assertEquals(3u, counterMetric.testGetValue())
    }

    @Test
    fun `test __other__ label with predefined labels`() {
        val counterMetric = CounterMetricType(
            CommonMetricData(
                disabled = false,
                category = "telemetry",
                lifetime = Lifetime.APPLICATION,
                name = "labeled_counter_metric",
                sendInPings = listOf("metrics"),
            ),
        )

        val labeledCounterMetric = LabeledMetricType<CounterMetricType>(
            CommonLabeledMetricData(
                cmd = CommonMetricData(
                    disabled = false,
                    category = "telemetry",
                    lifetime = Lifetime.APPLICATION,
                    name = "labeled_counter_metric",
                    sendInPings = listOf("metrics"),
                ),
            ),
            subMetric = counterMetric,
            labels = setOf("foo", "bar", "baz"),
        )

        labeledCounterMetric["foo"].add(1u)
        labeledCounterMetric["foo"].add(2u)
        labeledCounterMetric["bar"].add(1u)
        labeledCounterMetric["not_there"].add(1u)
        labeledCounterMetric["also_not_there"].add(1u)
        labeledCounterMetric["not_me"].add(1u)

        assertEquals(3u, labeledCounterMetric["foo"].testGetValue())
        assertEquals(1u, labeledCounterMetric["bar"].testGetValue())
        assertNull(labeledCounterMetric["baz"].testGetValue())
        // The rest all lands in the __other__ bucket
        assertEquals(3u, labeledCounterMetric["not_there"].testGetValue())
    }

    @Test
    fun `test __other__ label without predefined labels`() {
        val counterMetric = CounterMetricType(
            CommonMetricData(
                disabled = false,
                category = "telemetry",
                lifetime = Lifetime.APPLICATION,
                name = "labeled_counter_metric",
                sendInPings = listOf("metrics"),
            ),
        )

        val labeledCounterMetric = LabeledMetricType<CounterMetricType>(
            CommonLabeledMetricData(
                cmd = CommonMetricData(
                    disabled = false,
                    category = "telemetry",
                    lifetime = Lifetime.APPLICATION,
                    name = "labeled_counter_metric",
                    sendInPings = listOf("metrics"),
                ),
            ),
            subMetric = counterMetric,
        )

        for (i in 0..20) {
            labeledCounterMetric["label_$i"].add(1u)
        }
        // Go back and record in one of the real labels again
        labeledCounterMetric["label_0"].add(1u)

        assertEquals(2u, labeledCounterMetric["label_0"].testGetValue())
        for (i in 1..15) {
            assertEquals(1u, labeledCounterMetric["label_$i"].testGetValue())
        }
        assertEquals(5u, labeledCounterMetric["__other__"].testGetValue())
    }

    @Test
    fun `test __other__ label without predefined labels before Glean initialization`() {
        val counterMetric = CounterMetricType(
            CommonMetricData(
                disabled = false,
                category = "telemetry",
                lifetime = Lifetime.APPLICATION,
                name = "labeled_counter_metric",
                sendInPings = listOf("metrics"),
            ),
        )

        val labeledCounterMetric = LabeledMetricType<CounterMetricType>(
            CommonLabeledMetricData(
                cmd = CommonMetricData(
                    disabled = false,
                    category = "telemetry",
                    lifetime = Lifetime.APPLICATION,
                    name = "labeled_counter_metric",
                    sendInPings = listOf("metrics"),
                ),
            ),
            subMetric = counterMetric,
        )

        // Make sure Glean isn't initialized, and turn task queueing on
        Glean.testDestroyGleanHandle()

        for (i in 0..20) {
            labeledCounterMetric["label_$i"].add(1u)
        }
        // Go back and record in one of the real labels again
        labeledCounterMetric["label_0"].add(1u)

        // Initialize glean
        resetGlean(clearStores = false)

        assertEquals(2u, labeledCounterMetric["label_0"].testGetValue())
        for (i in 1..15) {
            assertEquals(1u, labeledCounterMetric["label_$i"].testGetValue())
        }
        assertEquals(5u, labeledCounterMetric["__other__"].testGetValue())
    }

    @Test
    fun `Ensure invalid labels on labeled counter go to __other__`() {
        val counterMetric = CounterMetricType(
            CommonMetricData(
                disabled = false,
                category = "telemetry",
                lifetime = Lifetime.APPLICATION,
                name = "labeled_counter_metric",
                sendInPings = listOf("metrics"),
            ),
        )

        val labeledCounterMetric = LabeledMetricType<CounterMetricType>(
            CommonLabeledMetricData(
                cmd = CommonMetricData(
                    disabled = false,
                    category = "telemetry",
                    lifetime = Lifetime.APPLICATION,
                    name = "labeled_counter_metric",
                    sendInPings = listOf("metrics"),
                ),
            ),
            subMetric = counterMetric,
        )

        // These are actually fine now.
        labeledCounterMetric["notSnakeCase"].add(1u)
        labeledCounterMetric[""].add(1u)
        labeledCounterMetric["with/slash"].add(1u)
        labeledCounterMetric["this_string_has_more_than_thirty_characters"].add(1u)
        labeledCounterMetric["Møøse"].add(1u)

        assertEquals(
            0u,
            labeledCounterMetric.testGetNumRecordedErrors(
                ErrorType.INVALID_LABEL,
            ),
        )
        assertEquals(
            null,
            labeledCounterMetric["__other__"].testGetValue(),
        )

        // More than 111 characters? Not okay.
        labeledCounterMetric["1".repeat(112)].add(1u)
        assertEquals(
            1u,
            labeledCounterMetric.testGetNumRecordedErrors(
                ErrorType.INVALID_LABEL,
            ),
        )
        assertEquals(
            1u,
            labeledCounterMetric["__other__"].testGetValue(),
        )
    }

    @Test
    fun `Ensure invalid labels on labeled boolean go to __other__`() {
        val booleanMetric = BooleanMetricType(
            CommonMetricData(
                disabled = false,
                category = "telemetry",
                lifetime = Lifetime.APPLICATION,
                name = "labeled_boolean_metric",
                sendInPings = listOf("metrics"),
            ),
        )

        val labeledBooleanMetric = LabeledMetricType<BooleanMetricType>(
            CommonLabeledMetricData(
                cmd = CommonMetricData(
                    disabled = false,
                    category = "telemetry",
                    lifetime = Lifetime.APPLICATION,
                    name = "labeled_boolean_metric",
                    sendInPings = listOf("metrics"),
                ),
            ),
            subMetric = booleanMetric,
        )

        // These are actually fine now.
        labeledBooleanMetric["notSnakeCase"].set(true)
        labeledBooleanMetric[""].set(true)
        labeledBooleanMetric["with/slash"].set(true)
        labeledBooleanMetric["this_string_has_more_than_thirty_characters"].set(true)
        labeledBooleanMetric["Møøse"].set(true)

        assertEquals(
            0u,
            labeledBooleanMetric.testGetNumRecordedErrors(
                ErrorType.INVALID_LABEL,
            ),
        )
        assertEquals(
            null,
            labeledBooleanMetric["__other__"].testGetValue(),
        )

        // More than 112 characters? Not okay.
        labeledBooleanMetric["1".repeat(112)].set(true)
        assertEquals(
            1u,
            labeledBooleanMetric.testGetNumRecordedErrors(
                ErrorType.INVALID_LABEL,
            ),
        )
        assertEquals(
            true,
            labeledBooleanMetric["__other__"].testGetValue(),
        )
    }

    @Test
    fun `Ensure invalid labels on labeled string go to __other__`() {
        val stringMetric = StringMetricType(
            CommonMetricData(
                disabled = false,
                category = "telemetry",
                lifetime = Lifetime.APPLICATION,
                name = "labeled_string_metric",
                sendInPings = listOf("metrics"),
            ),
        )

        val labeledStringMetric = LabeledMetricType<StringMetricType>(
            CommonLabeledMetricData(
                cmd = CommonMetricData(
                    disabled = false,
                    category = "telemetry",
                    lifetime = Lifetime.APPLICATION,
                    name = "labeled_string_metric",
                    sendInPings = listOf("metrics"),
                ),
            ),
            subMetric = stringMetric,
        )

        // These are actually fine now.
        labeledStringMetric["notSnakeCase"].set("foo")
        labeledStringMetric[""].set("foo")
        labeledStringMetric["with/slash"].set("foo")
        labeledStringMetric["this_string_has_more_than_thirty_characters"].set("foo")
        labeledStringMetric["Møøse"].set("foo")

        assertEquals(
            0u,
            labeledStringMetric.testGetNumRecordedErrors(
                ErrorType.INVALID_LABEL,
            ),
        )
        assertEquals(
            null,
            labeledStringMetric["__other__"].testGetValue(),
        )

        // More than 111 characters? Not okay.
        labeledStringMetric["1".repeat(112)].set("foo")
        assertEquals(
            1u,
            labeledStringMetric.testGetNumRecordedErrors(
                ErrorType.INVALID_LABEL,
            ),
        )
        assertEquals(
            "foo",
            labeledStringMetric["__other__"].testGetValue(),
        )
    }

    @Test
    fun `Test labeled string metric type`() {
        val stringMetric = StringMetricType(
            CommonMetricData(
                disabled = false,
                category = "telemetry",
                lifetime = Lifetime.APPLICATION,
                name = "labeled_string_metric",
                sendInPings = listOf("metrics"),
            ),
        )

        val labeledStringMetric = LabeledMetricType<StringMetricType>(
            CommonLabeledMetricData(
                cmd = CommonMetricData(
                    disabled = false,
                    category = "telemetry",
                    lifetime = Lifetime.APPLICATION,
                    name = "labeled_string_metric",
                    sendInPings = listOf("metrics"),
                ),
            ),
            subMetric = stringMetric,
        )

        labeledStringMetric["label1"].set("foo")
        labeledStringMetric["label2"].set("bar")

        assertEquals("foo", labeledStringMetric["label1"].testGetValue()!!)
        assertEquals("bar", labeledStringMetric["label2"].testGetValue()!!)
    }

    @Test
    fun `Test labeled boolean metric type`() {
        val booleanMetric = BooleanMetricType(
            CommonMetricData(
                disabled = false,
                category = "telemetry",
                lifetime = Lifetime.APPLICATION,
                name = "labeled_boolean_metric",
                sendInPings = listOf("metrics"),
            ),
        )

        val labeledBooleanMetric = LabeledMetricType<BooleanMetricType>(
            CommonLabeledMetricData(
                cmd = CommonMetricData(
                    disabled = false,
                    category = "telemetry",
                    lifetime = Lifetime.APPLICATION,
                    name = "labeled_boolean_metric",
                    sendInPings = listOf("metrics"),
                ),
            ),
            subMetric = booleanMetric,
        )

        labeledBooleanMetric["label1"].set(false)
        labeledBooleanMetric["label2"].set(true)

        assertFalse(labeledBooleanMetric["label1"].testGetValue()!!)
        assertTrue(labeledBooleanMetric["label2"].testGetValue()!!)
    }

    @Test
    fun `Test labeled quantity metric type`() {
        val quantityMetric = QuantityMetricType(
            CommonMetricData(
                disabled = false,
                category = "telemetry",
                lifetime = Lifetime.APPLICATION,
                name = "labeled_quantity_metric",
                sendInPings = listOf("metrics"),
            ),
        )

        val labeledQuantityMetric = LabeledMetricType<QuantityMetricType>(
            CommonLabeledMetricData(
                cmd = CommonMetricData(
                    disabled = false,
                    category = "telemetry",
                    lifetime = Lifetime.APPLICATION,
                    name = "labeled_quantity_metric",
                    sendInPings = listOf("metrics"),
                ),
            ),
            subMetric = quantityMetric,
        )

        labeledQuantityMetric["label1"].set(42uL)
        labeledQuantityMetric["label2"].set(43uL)

        assertEquals(42uL, labeledQuantityMetric["label1"].testGetValue()!!)
        assertEquals(43uL, labeledQuantityMetric["label2"].testGetValue()!!)
    }

    @Test(expected = IllegalStateException::class)
    fun `Test that labeled events are an exception`() {
        val eventMetric = EventMetricType<NoExtras>(
            CommonMetricData(
                disabled = false,
                category = "telemetry",
                lifetime = Lifetime.APPLICATION,
                name = "labeled_event_metric",
                sendInPings = listOf("metrics"),
            ),
            allowedExtraKeys = emptyList(),
        )

        val labeledEventMetric = LabeledMetricType<EventMetricType<NoExtras>>(
            CommonLabeledMetricData(
                cmd = CommonMetricData(
                    disabled = false,
                    category = "telemetry",
                    lifetime = Lifetime.APPLICATION,
                    name = "labeled_event_metric",
                    sendInPings = listOf("metrics"),
                ),
            ),
            subMetric = eventMetric,
        )

        labeledEventMetric["label1"]
    }

    // SKIPPED `test seen labels get reloaded from disk`
    // REASON This is tested on the Rust side. The Kotlin side has no way to inject data into the database.

    @Test
    fun `test recording to static labels by label index`() {
        val counterMetric = CounterMetricType(
            CommonMetricData(
                disabled = false,
                category = "telemetry",
                lifetime = Lifetime.APPLICATION,
                name = "labeled_counter_metric",
                sendInPings = listOf("metrics"),
            ),
        )

        val labeledCounterMetric = LabeledMetricType(
            CommonLabeledMetricData(
                cmd = CommonMetricData(
                    disabled = false,
                    category = "telemetry",
                    lifetime = Lifetime.APPLICATION,
                    name = "labeled_counter_metric",
                    sendInPings = listOf("metrics"),
                ),
            ),
            subMetric = counterMetric,
            labels = setOf("foo", "bar", "baz"),
        )

        // Increment using a label name first.
        labeledCounterMetric["foo"].add(2u)

        // Now only use label indices: "foo" first.
        labeledCounterMetric[0].add(1u)
        // Then "bar".
        labeledCounterMetric[1].add(1u)
        // Then some out of bound index: will go to "__other__".
        labeledCounterMetric[100].add(100u)

        // Use the testing API to get the values for the labels.
        assertEquals(3u, labeledCounterMetric["foo"].testGetValue())
        assertEquals(1u, labeledCounterMetric["bar"].testGetValue())
        assertEquals(100u, labeledCounterMetric["__other__"].testGetValue())
    }

    @Test
    fun `rapidly re-creating labeled metrics does not crash`() {
        // Regression test for bug 1733757.
        // The new implementation is different now,
        // but it still does the caching, so this is now a stress test of that implementation.

        val counterMetric = CounterMetricType(
            CommonMetricData(
                disabled = false,
                category = "telemetry",
                lifetime = Lifetime.APPLICATION,
                name = "labeled_nocrash_counter",
                sendInPings = listOf("metrics"),
            ),
        )

        val labeledCounterMetric = LabeledMetricType(
            CommonLabeledMetricData(
                cmd = CommonMetricData(
                    disabled = false,
                    category = "telemetry",
                    lifetime = Lifetime.APPLICATION,
                    name = "labeled_nocrash",
                    sendInPings = listOf("metrics"),
                ),
            ),
            subMetric = counterMetric,
            labels = setOf("foo"),
        )

        // We go higher than the maximum of `(1<<15)-1 = 32767`.
        val maxAttempts = 1 shl 16
        for (ignored in 1..maxAttempts) {
            labeledCounterMetric["foo"].add(1u)
        }

        assertEquals(maxAttempts.toUInt(), labeledCounterMetric["foo"].testGetValue())
        assertEquals(0u, labeledCounterMetric.testGetNumRecordedErrors(ErrorType.INVALID_LABEL))
    }

    @Test
    fun `test labeled metric testGetValue`() {
        val counterMetric = CounterMetricType(
            CommonMetricData(
                disabled = false,
                category = "telemetry",
                lifetime = Lifetime.APPLICATION,
                name = "labeled_counter_metric",
                sendInPings = listOf("metrics"),
            ),
        )

        val labeledCounterMetric = LabeledMetricType(
            CommonLabeledMetricData(
                cmd = CommonMetricData(
                    disabled = false,
                    category = "telemetry",
                    lifetime = Lifetime.APPLICATION,
                    name = "labeled_counter_metric",
                    sendInPings = listOf("metrics"),
                ),
            ),
            subMetric = counterMetric,
        )

        labeledCounterMetric["label1"].add(1u)
        labeledCounterMetric["label2"].add(2u)

        val values = labeledCounterMetric.testGetValue()
        assertEquals(2, values.size)
        assertEquals(1u, values["label1"])
        assertEquals(2u, values["label2"])
    }

    @Test
    fun `test labeled memory distribution`() {
        val metric = MemoryDistributionMetricType(
            CommonMetricData(
                disabled = false,
                category = "telemetry",
                lifetime = Lifetime.PING,
                name = "memory_distribution",
                sendInPings = listOf("store1"),
            ),
            memoryUnit = MemoryUnit.KILOBYTE,
        )

        val labeledMetric = LabeledMetricType<MemoryDistributionMetricType>(
            MemoryDistributionLabeledMetricData(
                cmd = CommonMetricData(
                    disabled = false,
                    category = "telemetry",
                    lifetime = Lifetime.APPLICATION,
                    name = "labeled_memory_distribution",
                    sendInPings = listOf("store1"),
                ),
                unit = MemoryUnit.KILOBYTE,
            ),
            subMetric = metric,
        )

        labeledMetric["label1"].accumulate(1uL)
        labeledMetric["label2"].accumulate(2uL)

        val kb = 1024uL
        assertEquals(1uL * kb, labeledMetric["label1"].testGetValue()!!.sum)
        assertEquals(2uL * kb, labeledMetric["label2"].testGetValue()!!.sum)
    }
}
