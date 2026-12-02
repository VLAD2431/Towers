package VLADMIX90.towers.game;

import VLADMIX90.towers.config.ConfigManager;
import VLADMIX90.towers.menu.MenuHolder;
import VLADMIX90.towers.menu.MenuManager;
import VLADMIX90.towers.menu.MenuType;
import VLADMIX90.towers.model.PlayerQuestData;
import VLADMIX90.towers.model.Quest;
import VLADMIX90.towers.model.QuestState;
import VLADMIX90.towers.quest.QuestManager;
import VLADMIX90.towers.wave.WaveConfig;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.mockito.Mockito.*;

class ChunkComputerRefreshTest {
    @ParameterizedTest
    @CsvSource({"CHUNK_MAP, false, 1", "CHUNK_MAP, true, 0", "TOWER, false, 0"})
    void completedSearchRefreshesOnlyTheOpenAuthorizedMap(MenuType type, boolean preview, int refreshes) {
        JavaPlugin plugin = mock(JavaPlugin.class);
        Server server = mock(Server.class);
        when(plugin.getServer()).thenReturn(server);
        when(server.getScheduler()).thenReturn(mock(BukkitScheduler.class));
        QuestManager quests = mock(QuestManager.class);
        MenuManager menus = mock(MenuManager.class);
        WaveConfig waves = mock(WaveConfig.class);
        when(waves.typeIds()).thenReturn(List.of("test"));
        Player player = mock(Player.class);
        UUID id = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(id);
        when(player.isOnline()).thenReturn(true);
        when(server.getPlayer(id)).thenReturn(player);
        PlayerQuestData data = new PlayerQuestData(id);
        Quest quest = new Quest(UUID.randomUUID(), "test", "test", QuestState.CALIBRATED, 1, "test");
        data.select(quest.id());
        data.computerChunk(UUID.randomUUID(), 0, 0, 1);
        when(quests.data(id)).thenReturn(data);
        when(quests.isLoaded(id)).thenReturn(true);
        when(quests.selected(id)).thenReturn(Optional.of(quest));
        InventoryView view = mock(InventoryView.class);
        Inventory inventory = mock(Inventory.class);
        when(player.getOpenInventory()).thenReturn(view);
        when(view.getTopInventory()).thenReturn(inventory);
        when(inventory.getHolder()).thenReturn(new MenuHolder(type, preview));
        CompletableFuture<Boolean> search = new CompletableFuture<>();
        GameManager game = new GameManager(plugin, mock(ConfigManager.class), quests, menus, waves) {
            @Override CompletableFuture<Boolean> ensureDryWaveChunk(UUID owner, PlayerQuestData current) {
                return search;
            }
            @Override void spawnRift(Player current) { }
        };

        game.startWaves(player, 1);
        verifyNoInteractions(menus);
        data.waveChunk(data.computerWorld(), 20, 0);
        search.complete(true);

        verify(menus, times(refreshes)).openChunkMap(player, MenuManager.ChunkMapView.READY);
    }
}
