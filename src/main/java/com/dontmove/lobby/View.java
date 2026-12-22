package com.dontmove.lobby;

import java.util.UUID;

/** What a machine may know about the viewer while it is drawn. */
public record View(UUID self, float pt, float yaw, float charge, float mic, float cameraYaw) {}
