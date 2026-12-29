package astral_mekanism.patterns.integration;

import java.util.Optional;

import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import net.minecraft.world.entity.player.Player;

public record PatternRefundActionSource(IActionHost host) implements IActionSource {
    @Override
    public Optional<Player> player() {
        return Optional.empty();
    }

    @Override
    public Optional<IActionHost> machine() {
        return Optional.of(host);
    }

    @Override
    public <T> Optional<T> context(Class<T> type) {
        return type == PatternRefundActionSource.class ? Optional.of(type.cast(this)) : Optional.empty();
    }
}
