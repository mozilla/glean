/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.samples.gleancore

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import mozilla.telemetry.glean.Glean
import org.mozilla.samples.gleancore.GleanMetrics.BrowserEngagement
import org.mozilla.samples.gleancore.GleanMetrics.Party
import org.mozilla.samples.gleancore.GleanMetrics.Pings
import org.mozilla.samples.gleancore.GleanMetrics.SyncAuth
import org.mozilla.samples.gleancore.GleanMetrics.Test
import org.mozilla.samples.gleancore.databinding.ActivityMainBinding

// 42 is magic! It's a test value.
@Suppress("MagicNumber", "LongMethod")
open class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var serviceIntent: Intent

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        serviceIntent = Intent(this, SampleBackgroundProcess::class.java)

        // Start the background service to test recording metrics and sending pings in from off
        // the main process
        startService(serviceIntent)

        setContentView(binding.root)

        Test.isStarted.set(true)

        // Generate an event when user clicks on the button.
        binding.buttonGenerateData.setOnClickListener {
            // These first two actions, adding to the string list and incrementing the counter are
            // tied to a user lifetime metric which is persistent from launch to launch.

            // Adds the EditText's text content as a new string in the string list metric from the
            // metrics.yaml file.
            Test.stringList.add(binding.etStringListInput.text.toString())
            // Clear current text to help indicate something happened
            binding.etStringListInput.setText("")

            // Increments the test_counter metric from the metrics.yaml file.
            Test.counter.add()

            // Record an object
            val balloons = Party.BalloonsObject()
            val labels = Party.BalloonsObjectItemLabels()
            labels.add("round")
            balloons.add(Party.BalloonsObjectItem(colour = "red", diameter = 5, labels = labels))
            balloons.add(Party.BalloonsObjectItem(colour = "green"))
            Party.balloons.set(balloons)

            val ch = Party.ChooserObject()
            var f = Party.ChooserObjectItem(key = "fortytwo", value = Party.ChooserObjectItemValueEnum.Number(42))
            ch.add(f)
            f = Party.ChooserObjectItem(key = "to-be", value = Party.ChooserObjectItemValueEnum.Boolean(false))
            ch.add(f)
            Party.chooser.set(ch)

            val animals = Party.AnimalsObject()
            animals.add("Dog")
            animals.add("Cat")
            Party.animals.set(animals)

            // This is referencing the event ping named 'click' from the metrics.yaml file. In
            // order to illustrate adding extra information to the event, it is also adding to the
            // 'extras' field a dictionary of values.  Note that the dictionary keys must be
            // declared in the metrics.yaml file under the 'extra_keys' section of an event metric.
            BrowserEngagement.click.record(BrowserEngagement.ClickExtra(key1 = "extra_value_1", key2 = "extra_value_2"))

            // An event without any extra keys
            BrowserEngagement.eventNoKeys.record()

            val text = "Data generated"
            val duration = Toast.LENGTH_SHORT
            val toast = Toast.makeText(applicationContext, text, duration)
            toast.show()
        }

        binding.buttonSubmit.setOnClickListener {
            Pings.sample.submit()
            val text = "Sample ping submitted"
            val duration = Toast.LENGTH_SHORT
            val toast = Toast.makeText(applicationContext, text, duration)
            toast.show()
        }

        // Flows pilot: one button per Fenix `sync_auth` event, so event orderings can be tried by hand.
        val syncAuthEvents = listOf(
            "opened" to { SyncAuth.opened.record() },
            "scan_pairing" to { SyncAuth.scanPairing.record() },
            "pairing_scanner_closed" to { SyncAuth.pairingScannerClosed.record() },
            "use_email" to { SyncAuth.useEmail.record() },
            "sign_in" to { SyncAuth.signIn.record() },
            "sign_up" to { SyncAuth.signUp.record() },
            "paired" to { SyncAuth.paired.record() },
            "other_external" to { SyncAuth.otherExternal.record() },
            "closed" to { SyncAuth.closed.record() },
        )
        for ((name, record) in syncAuthEvents) {
            binding.syncAuthButtons.addView(
                Button(this).apply {
                    text = "sync_auth.$name"
                    isAllCaps = false
                    setOnClickListener {
                        record()
                        Log.i("GleanFlows", "recorded sync_auth.$name")
                    }
                },
            )
        }

        // testGetFlowEnds is restricted to tests; this pilot button is the intended exception.
        @SuppressLint("RestrictedApi")
        fun showFlowEnds() {
            val ends = Glean.testGetFlowEnds()
            val lines = ends?.map { "${it.extra}" } ?: emptyList()
            val text = if (lines.isEmpty()) "No flow ends pending" else lines.joinToString("\n")
            Log.i("GleanFlows", text)
            binding.flowEndsText.text = text
        }
        binding.buttonShowFlowEnds.setOnClickListener { showFlowEnds() }

        binding.buttonSubmitEvents.setOnClickListener {
            Glean.submitPingByName("events")
            Toast.makeText(applicationContext, "Events ping submitted", Toast.LENGTH_SHORT).show()
        }

        binding.uploadSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                binding.gleanEnabledText.setText("Glean is enabled")
                Glean.setCollectionEnabled(true)
            } else {
                binding.gleanEnabledText.setText("Glean is disabled")
                Glean.setCollectionEnabled(false)
            }
        }

        Test.timespan.stop()
    }

    override fun onDestroy() {
        stopService(serviceIntent)
        super.onDestroy()
    }
}
