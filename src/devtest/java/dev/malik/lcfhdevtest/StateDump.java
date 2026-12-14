package dev.malik.lcfhdevtest;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import dev.malik.lcftbhook.data.ChunkPosKey;
import dev.malik.lcftbhook.data.FtbHookSavedData;
import dev.malik.lcftbhook.data.Region;
import dev.malik.lcftbhook.port.Backends;
import dev.malik.lcftbhook.port.claim.ClaimPort;
import dev.malik.lcftbhook.port.claim.ClaimRank;
import dev.malik.lcftbhook.port.currency.CurrencyAccount;
import dev.malik.lcftbhook.port.currency.CurrencyPort;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.UUID;

/**
 * Server-side ground truth for agent-driven tests (Zeta Dev Bridge): {@code /lcfhtest state player <name>}
 * and {@code /lcfhtest state chunk <blockX> <blockZ> [dimension]} print one JSON object - team,
 * rank, balances, claim owner, region and its protection fields, force-load - read through the
 * mod's own ports, so it works the same in every claim x currency environment. Read-only.
 */
final class StateDump {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private StateDump() {
    }

    static int player(CommandSourceStack source, String name) {
        MinecraftServer server = source.getServer();
        ServerPlayer player = server.getPlayerList().getPlayerByName(name);
        if (player == null) {
            // Offline dev names resolve to real Mojang UUIDs through the profile cache, so online only.
            source.sendFailure(Component.literal("player " + name + " is not online"));
            return 0;
        }
        JsonObject json = new JsonObject();
        json.addProperty("player", player.getGameProfile().getName());
        json.addProperty("uuid", player.getUUID().toString());
        json.addProperty("permissionLevel", server.getProfilePermissions(player.getGameProfile()));
        json.addProperty("gameMode", player.gameMode.getGameModeForPlayer().getName());
        json.addProperty("dimension", player.level().dimension().location().toString());
        json.addProperty("blockPos", player.blockPosition().toShortString());
        json.addProperty("chunk", player.chunkPosition().x + "," + player.chunkPosition().z);

        ClaimPort claims = Backends.claim();
        CurrencyPort currency = Backends.currency();
        json.add("playerAccount", account(currency == null ? null : currency.playerAccount(server, player.getUUID())));
        UUID teamId = claims == null ? null : claims.teamIdForPlayer(server, player.getUUID());
        if (teamId != null) {
            JsonObject team = team(server, claims, teamId);
            ClaimRank rank = claims.rankOf(server, teamId, player.getUUID());
            team.addProperty("rank", rank == null ? "none" : rank.toString());
            team.addProperty("canSpend", currency != null && currency.canPlayerSpend(server, teamId, player.getUUID()));
            team.add("account", account(currency == null ? null : currency.teamAccount(server, teamId)));
            json.add("team", team);
        }
        send(source, json);
        return 1;
    }

    static int chunk(CommandSourceStack source, int blockX, int blockZ, String dimensionId) {
        MinecraftServer server = source.getServer();
        ResourceLocation location = ResourceLocation.tryParse(dimensionId);
        if (location == null) {
            source.sendFailure(Component.literal("bad dimension id " + dimensionId));
            return 0;
        }
        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, location);
        ChunkPos pos = new ChunkPos(blockX >> 4, blockZ >> 4);
        ClaimPort claims = Backends.claim();
        JsonObject json = new JsonObject();
        json.addProperty("dimension", location.toString());
        json.addProperty("chunk", pos.x + "," + pos.z);
        if (claims == null) {
            json.addProperty("error", "no claim backend active");
            send(source, json);
            return 0;
        }
        ClaimPort.ChunkKey key = new ClaimPort.ChunkKey(dimension, pos);
        UUID owner = claims.ownerTeamOf(server, dimension, pos.x, pos.z);
        json.addProperty("claimed", owner != null);
        if (owner != null) {
            json.add("owner", team(server, claims, owner));
            json.addProperty("forceLoaded", claims.isForceLoaded(server, key));
            FtbHookSavedData data = FtbHookSavedData.get(server);
            UUID regionId = data.getChunkRegion(owner, ChunkPosKey.encode(key));
            Region region = regionId == null ? null : data.getRegion(owner, regionId);
            if (region != null) {
                JsonObject regionJson = new JsonObject();
                regionJson.addProperty("id", region.id().toString());
                regionJson.addProperty("name", region.name());
                regionJson.addProperty("default", region.isDefault());
                JsonObject properties = new JsonObject();
                region.properties().forEach(properties::addProperty);
                regionJson.add("protection", properties);
                regionJson.addProperty("note", "protection lists non-minimum fields only; absent = unprotected");
                json.add("region", regionJson);
            }
        }
        send(source, json);
        return 1;
    }

    private static JsonObject team(MinecraftServer server, ClaimPort claims, UUID teamId) {
        JsonObject team = new JsonObject();
        team.addProperty("id", teamId.toString());
        team.addProperty("name", claims.teamDisplayName(server, teamId));
        team.addProperty("party", claims.isPartyTeam(server, teamId));
        UUID owner = claims.ownerOf(server, teamId);
        team.addProperty("owner", owner == null ? null : nameOf(server, owner));
        team.addProperty("members", claims.members(server, teamId).stream().map(member -> nameOf(server, member)).toList().toString());
        team.addProperty("claimedChunks", claims.claimedChunkCount(server, teamId));
        team.addProperty("forceLoadedChunks", claims.forceLoadedChunks(server, teamId).size());
        return team;
    }

    private static JsonObject account(CurrencyAccount account) {
        JsonObject json = new JsonObject();
        if (account == null) {
            json.addProperty("exists", false);
            return json;
        }
        json.addProperty("exists", true);
        json.addProperty("owner", account.ownerDisplayName());
        json.addProperty("balanceCopper", account.balanceCopper());
        json.addProperty("balance", account.balanceText().getString());
        return json;
    }

    private static String nameOf(MinecraftServer server, UUID playerId) {
        ServerPlayer online = server.getPlayerList().getPlayer(playerId);
        return online != null ? online.getGameProfile().getName() : playerId.toString();
    }

    private static void send(CommandSourceStack source, JsonObject json) {
        String text = GSON.toJson(json);
        source.sendSuccess(() -> Component.literal(text), false);
    }
}
