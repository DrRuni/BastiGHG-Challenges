package runi.myddns.challenges.core.player;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import runi.myddns.challenges.ChallengeMain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;

public class NightVisionManager implements Listener {

    private static final PotionEffectType NIGHT_VISION =
            PotionEffectType.NIGHT_VISION;

    private final Map<UUID, PotionEffect> naturalEffects =
            new HashMap<>();

    private final Set<UUID> automaticPlayers =
            new HashSet<>();

    private final ChallengeMain plugin;

    private final Set<UUID> internalChanges = new HashSet<>();

    public NightVisionManager(ChallengeMain plugin) {
        this.plugin = plugin;
    }

    public void apply(Player player, boolean enabled) {
        if (player == null) return;

        UUID uuid = player.getUniqueId();

        if (enabled) {

            if (!automaticPlayers.contains(uuid)) {

                PotionEffect existing =
                        player.getPotionEffect(NIGHT_VISION);

                if (existing != null) {
                    naturalEffects.put(uuid, existing);
                }

                automaticPlayers.add(uuid);
            }

            PotionEffect current = player.getPotionEffect(NIGHT_VISION);

            if (current != null
                    && current.isInfinite()
                    && current.getAmplifier() == 0) {
                return;
            }

            internalChanges.add(uuid);

            try {
                player.addPotionEffect(
                        new PotionEffect(
                                NIGHT_VISION,
                                -1,
                                0,
                                false,
                                false,
                                false
                        )
                );
            } finally {
                internalChanges.remove(uuid);
            }

        } else {

            removeAutomatic(player);
        }
    }

    public void removeAutomatic(Player player) {
        if (player == null) return;

        UUID uuid = player.getUniqueId();

        if (!automaticPlayers.remove(uuid)) return;

        PotionEffect natural = naturalEffects.remove(uuid);

        internalChanges.add(uuid);

        try {
            player.removePotionEffect(NIGHT_VISION);

            if (natural != null && (natural.isInfinite() || natural.getDuration() > 0)) {
                player.addPotionEffect(natural);
            }
        } finally {
            internalChanges.remove(uuid);
        }
    }

    public List<PotionEffect> getEffectsForSave(Player player) {

        List<PotionEffect> effects =
                new ArrayList<>();

        UUID uuid = player.getUniqueId();

        for (PotionEffect effect :
                player.getActivePotionEffects()) {

            if (effect.getType().equals(NIGHT_VISION)
                    && automaticPlayers.contains(uuid)) {

                PotionEffect natural =
                        naturalEffects.get(uuid);

                if (natural != null && (natural.isInfinite() || natural.getDuration() > 0)) {
                    effects.add(natural);
                }

                continue;
            }

            effects.add(effect);
        }

        return effects;
    }


    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPotionEffect(EntityPotionEffectEvent event) {

        if (!(event.getEntity() instanceof Player player)) return;
        if (!event.getModifiedType().equals(NIGHT_VISION)) return;

        UUID uuid = player.getUniqueId();

        if (!automaticPlayers.contains(uuid)) return;
        if (internalChanges.contains(uuid)) return;

        PotionEffect newEffect = event.getNewEffect();

        if (newEffect != null) {

            // Normale Nachtsicht getrennt speichern.
            if (!newEffect.isInfinite()) {
                naturalEffects.put(uuid, newEffect);
            }

            // Automatische Nachtsicht nicht überschreiben.
            event.setCancelled(true);
            return;
        }

        // Entfernen zulassen, beispielsweise beim Tod oder Reset.
        naturalEffects.remove(uuid);
    }

    public void startDurationTicker() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {

            naturalEffects.replaceAll((_, effect) -> {

                if (effect.isInfinite()) return effect;

                int remaining = Math.max(0, effect.getDuration() - 20);

                return new PotionEffect(
                        effect.getType(),
                        remaining,
                        effect.getAmplifier(),
                        effect.isAmbient(),
                        effect.hasParticles(),
                        effect.hasIcon()
                );
            });

            naturalEffects.entrySet().removeIf(
                    entry -> !entry.getValue().isInfinite()
                            && entry.getValue().getDuration() <= 0
            );

        }, 20L, 20L);
    }

    public void clearTracking(Player player) {
        if (player == null) return;

        UUID uuid = player.getUniqueId();

        automaticPlayers.remove(uuid);
        naturalEffects.remove(uuid);
    }
}

