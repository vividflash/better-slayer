/*
 * Copyright (c) 2026, vividflash
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON
 * ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.vividflash.slayer;

import com.google.inject.Provides;
import com.vividflash.slayer.features.Feature;
import com.vividflash.slayer.features.MasterRulesFeature;
import com.vividflash.slayer.features.NieveInsteadOfSteveFeature;
import com.vividflash.slayer.features.TaskAreaFeature;
import com.vividflash.slayer.features.TaskChoiceOddsFeature;
import com.vividflash.slayer.features.TaskSorterFeature;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@Slf4j
@PluginDescriptor(
    name = "Better Slayer",
    description = "Mortimer Task Odds, Master Rules, Task Sorting, Nieve",
    tags = {"slayer", "nieve", "mortimer", "task", "boost"}
)
public class SlayerPlugin extends Plugin
{
    private static final String LAST_SEEN_VERSION_KEY = "lastSeenVersion";

    // The release the one-time notice below belongs to, not the packaged version.
    private static final String VERSION = "1.5";
    private static final String UPDATE_MESSAGE =
        "Better Slayer v" + VERSION
            + ": Fixed the Task Lock Icons in the Task Sorter";

    // Dark red for the one-time notice, legible on either chatbox background.
    private static final Color UPDATE_MESSAGE_COLOR = new Color(0x8B0000);

    @Inject
    private ConfigManager configManager;

    @Inject
    private ChatMessageManager chatMessageManager;

    @Inject
    private NieveInsteadOfSteveFeature nieveInsteadOfSteveFeature;

    @Inject
    private MasterRulesFeature masterRulesFeature;

    @Inject
    private TaskAreaFeature taskAreaFeature;

    @Inject
    private TaskSorterFeature taskSorterFeature;

    @Inject
    private TaskChoiceOddsFeature taskChoiceOddsFeature;

    private final List<Feature> features = new ArrayList<>();

    @Override
    protected void startUp()
    {
        features.add(nieveInsteadOfSteveFeature);
        features.add(masterRulesFeature);
        features.add(taskAreaFeature);
        features.add(taskSorterFeature);
        features.add(taskChoiceOddsFeature);
        if (log.isDebugEnabled())
        {
            log.debug("[state] startUp, features={}", features.size());
        }
        features.forEach(Feature::startUp);
    }

    @Override
    protected void shutDown()
    {
        if (log.isDebugEnabled())
        {
            log.debug("[state] shutDown");
        }
        features.forEach(Feature::shutDown);
        features.clear();
    }

    // Shows the update notice once, on the first login after the version changes. The stored
    // version gates it, so no per-login flag is needed.
    // Each feature logs its settings once at startup; this logs every later change, so a
    // setting switched mid-session shows up in the dev log too.
    @Subscribe
    public void onConfigChanged(ConfigChanged event)
    {
        if (log.isDebugEnabled() && SlayerConfig.GROUP.equals(event.getGroup()))
        {
            log.debug("[config] changed {}: {} -> {}", event.getKey(), event.getOldValue(), event.getNewValue());
        }
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        if (event.getGameState() != GameState.LOGGED_IN
            || VERSION.equals(configManager.getConfiguration(SlayerConfig.GROUP, LAST_SEEN_VERSION_KEY)))
        {
            return;
        }

        if (log.isDebugEnabled())
        {
            log.debug("[update] notice shown for version {}", VERSION);
        }
        configManager.setConfiguration(SlayerConfig.GROUP, LAST_SEEN_VERSION_KEY, VERSION);
        chatMessageManager.queue(QueuedMessage.builder()
            .type(ChatMessageType.CONSOLE)
            .runeLiteFormattedMessage(new ChatMessageBuilder()
                .append(UPDATE_MESSAGE_COLOR, UPDATE_MESSAGE)
                .build())
            .build());
    }

    @Provides
    SlayerConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(SlayerConfig.class);
    }
}
