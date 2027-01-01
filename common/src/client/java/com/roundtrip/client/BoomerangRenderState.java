package com.roundtrip.client;

import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;

/** Client render snapshot carrying a boomerang's visual profile and normalized flight direction. */
public final class BoomerangRenderState extends ThrownItemRenderState {
  public BoomerangVisualProfile profile = BoomerangVisualProfile.DEFAULT;
  public double dirX;
  public double dirY;
  public double dirZ;
  public boolean hasTrailDirection;
  public boolean expanded;
  public boolean caughtVisualOnly;
  public float burstAge;
  public double burstOffsetX;
  public double burstOffsetY;
  public double burstOffsetZ;
}
