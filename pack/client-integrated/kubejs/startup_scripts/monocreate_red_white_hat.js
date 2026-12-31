// Original Materie/AI-assisted pack customization, 2026-12-31; MIT.
(function () {
  var id = 'kubejs:red_white_hat';
  var registries = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries');
  var curios = Java.loadClass('top.theillusivec4.curios.api.CuriosApi');
  var applicable = Java.loadClass('net.neoforged.neoforge.event.entity.living.MobEffectEvent$Applicable');
  var result = Java.loadClass('net.neoforged.neoforge.event.entity.living.MobEffectEvent$Applicable$Result');
  var priority = Java.loadClass('net.neoforged.bus.api.EventPriority');
  var serverPlayer = Java.loadClass('net.minecraft.server.level.ServerPlayer');

  StartupEvents.registry('item', function (event) {
    event.create(id)
      .displayName('Red & White Hat')
      .maxStackSize(1)
      .parentModel('kubejs:item/red_white_hat_model')
      .tag('curios:head')
      .tag('eclipticseasons:heat_protective_helmets')
      .tooltip(Text.gray('Blocks heatstroke while worn in the head accessory slot.'));
  });

  function isHat(stack) {
    return !stack.isEmpty() && String(registries.ITEM.getKey(stack.getItem())) === id;
  }

  // Ecliptic Seasons 0.15.5.1 only scans armor, not Curios. Deny just its
  // heatstroke effect; no fire resistance, armor changes or lingering buff.
  NativeEvents.onEvent(priority.LOWEST, applicable, function (event) {
    if (!(event.getEntity() instanceof serverPlayer)) return;
    var effect = event.getEffectInstance();
    if (String(registries.MOB_EFFECT.getKey(effect.getEffect().value())) !== 'eclipticseasons:heat_stroke') return;
    var inventory = curios.getCuriosInventory(event.getEntity()).orElse(null);
    if (inventory === null) return;
    var head = inventory.getStacksHandler('head').orElse(null);
    if (head === null) return;
    var equipped = head.getStacks();
    var cosmetic = head.getCosmeticStacks();
    for (var i = 0; i < head.getSlots(); i++) {
      if (!inventory.isSlotActive('head', i)) continue;
      // The cosmetic column is intentionally supported as well as the main
      // head slot, so the hat can coexist with another head accessory.
      if (isHat(equipped.getStackInSlot(i)) ||
          (head.hasCosmetic() && isHat(cosmetic.getStackInSlot(i)))) {
        event.setResult(result.DO_NOT_APPLY);
        return;
      }
    }
  });

  // Never resolve client renderer classes on a dedicated server.
  if (Platform.isClientEnvironment()) {
    var rendererRegistry = Java.loadClass('top.theillusivec4.curios.api.client.CuriosRendererRegistry');
    var curioRenderer = Java.loadClass('top.theillusivec4.curios.api.client.ICurioRenderer');
    var minecraft = Java.loadClass('net.minecraft.client.Minecraft');
    var customHead = Java.loadClass('net.minecraft.client.renderer.entity.layers.CustomHeadLayer');
    var displayContext = Java.loadClass('net.minecraft.world.item.ItemDisplayContext');
    var overlay = Java.loadClass('net.minecraft.client.renderer.texture.OverlayTexture');

    // init precedes item registration in this KubeJS build; postInit runs
    // after registration, before Curios loads renderers with the player layers.
    StartupEvents.postInit(function () {
      rendererRegistry.register(Item.of(id).getItem(), function () {
        return Java.cast(curioRenderer, function (stack, context, poses, parent, buffers, light) {
          var wearer = context.entity();
          poses.pushPose();
          try {
            parent.getModel().getHead().translateAndRotate(poses);
            customHead.translateToHead(poses, false);
            // HEAD applies the model's own Blockbench transform unchanged.
            minecraft.getInstance().getItemRenderer().renderStatic(
              stack, displayContext.HEAD, light, overlay.NO_OVERLAY,
              poses, buffers, wearer.level, wearer.getId());
          } finally {
            poses.popPose();
          }
        });
      });
    });
  }
})();
