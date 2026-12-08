package com.imherobrine.common;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.List;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public final class HerobrineStructureBuilder {
    private static final int MAX_BLOCKS = 12000;
    private static final long MAX_SCHEMATIC_BYTES = 8_000_000L;

    public record PreviewBlock(int x, int y, int z, BlockState state) {
    }

    public record HorizontalOffset(int x, int z) {
    }

    private record ImportedBlock(int x, int y, int z, BlockState state) {
    }

    private HerobrineStructureBuilder() {
    }

    public static List<PreviewBlock> previewBlocks(HerobrineStructureType type) {
        List<PreviewBlock> blocks = new java.util.ArrayList<>();
        switch (type) {
            case SAND_PYRAMID_SMALL, SAND_PYRAMID_MEDIUM, SAND_PYRAMID_LARGE,
                    COBBLE_PYRAMID_SMALL, COBBLE_PYRAMID_MEDIUM, COBBLE_PYRAMID_LARGE -> {
                int width = switch (type) {
                    case SAND_PYRAMID_SMALL, COBBLE_PYRAMID_SMALL -> 5;
                    case SAND_PYRAMID_MEDIUM, COBBLE_PYRAMID_MEDIUM -> 9;
                    default -> 13;
                };
                BlockState state = (type.name().startsWith("SAND") ? Blocks.SAND : Blocks.COBBLESTONE).defaultBlockState();
                for (int layer = 0; layer < (width + 1) / 2; layer++) {
                    int half = width / 2 - layer;
                    for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) {
                        blocks.add(new PreviewBlock(x, layer, z, state));
                    }
                }
            }
            case WORD_STOP, WORD_HEROBRINE, LETTER_H, LETTER_E, LETTER_R, LETTER_O, LETTER_B, LETTER_I, LETTER_N -> {
                String word = switch (type) {
                    case WORD_STOP -> "STOP";
                    case WORD_HEROBRINE -> "HEROBRINE";
                    default -> type.name().substring("LETTER_".length());
                };
                int offset = 0;
                BlockState state = Blocks.GLOWSTONE.defaultBlockState();
                for (char character : word.toCharArray()) {
                    String[] rows = glyph(character);
                    if (rows != null) for (int y = 0; y < rows.length; y++) for (int x = 0; x < rows[y].length(); x++) {
                        if (rows[y].charAt(x) == '1') blocks.add(new PreviewBlock(offset + x, 6 - y, 0, state));
                    }
                    offset += 6;
                }
            }
            case MINE_TUNNEL -> {
                BlockState stone = Blocks.COBBLESTONE.defaultBlockState();
                BlockState torch = Blocks.REDSTONE_WALL_TORCH.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.RedstoneWallTorchBlock.FACING, Direction.SOUTH);
                for (int length = 0; length < 16; length++) {
                    for (int y = -1; y <= 2; y++) for (int side = -1; side <= 2; side++) {
                        if (y == -1 || y == 2 || side == -1 || side == 2) {
                            blocks.add(new PreviewBlock(length, y, side, stone));
                        }
                    }
                    if (length % 4 == 1) blocks.add(new PreviewBlock(length, 1, 0, torch));
                }
            }
            case CREEPY_SIGNS -> {
                for (int i = 0; i < 3; i++) blocks.add(new PreviewBlock(i * 2, 0, 0, Blocks.OAK_SIGN.defaultBlockState()));
            }
            case HEROBRINE_TOTEM -> {
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                    blocks.add(new PreviewBlock(x, 0, z, (x == 0 && z == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.GOLD_BLOCK).defaultBlockState()));
                }
                blocks.add(new PreviewBlock(0, 1, 0, Blocks.NETHERRACK.defaultBlockState()));
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    blocks.add(new PreviewBlock(side.getStepX(), 1, side.getStepZ(),
                            Blocks.REDSTONE_WALL_TORCH.defaultBlockState().setValue(net.minecraft.world.level.block.RedstoneWallTorchBlock.FACING, side)));
                }
                blocks.add(new PreviewBlock(0, 2, 0, Blocks.FIRE.defaultBlockState()));
            }
        }
        return List.copyOf(blocks);
    }

    public static void build(ServerPlayer player, HerobrineStructureType type, int rotation) {
        ServerLevel level = (ServerLevel) player.level();
        HitResult hit = player.pick(70, 0, false);
        BlockPos origin = hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                ? blockHit.getBlockPos().relative(blockHit.getDirection())
                : player.blockPosition().relative(player.getDirection(), 5);
        if (!level.hasChunkAt(origin) || origin.distSqr(player.blockPosition()) > 70 * 70) {
            player.displayClientMessage(Component.translatable("message.imherobrine.structure_out_of_range"), true);
            return;
        }
        int before = 0;
        switch (type) {
            case SAND_PYRAMID_SMALL -> before = pyramid(level, origin, Blocks.SAND, 5);
            case SAND_PYRAMID_MEDIUM -> before = pyramid(level, origin, Blocks.SAND, 9);
            case SAND_PYRAMID_LARGE -> before = pyramid(level, origin, Blocks.SAND, 13);
            case COBBLE_PYRAMID_SMALL -> before = pyramid(level, origin, Blocks.COBBLESTONE, 5);
            case COBBLE_PYRAMID_MEDIUM -> before = pyramid(level, origin, Blocks.COBBLESTONE, 9);
            case COBBLE_PYRAMID_LARGE -> before = pyramid(level, origin, Blocks.COBBLESTONE, 13);
            case WORD_STOP -> before = pixelText(level, origin, "STOP", rotation);
            case WORD_HEROBRINE -> before = pixelText(level, origin, "HEROBRINE", rotation);
            case LETTER_H, LETTER_E, LETTER_R, LETTER_O, LETTER_B, LETTER_I, LETTER_N -> before = pixelText(level, origin, type.name().substring(7), rotation);
            case MINE_TUNNEL -> before = tunnel(level, origin, rotation);
            case CREEPY_SIGNS -> before = signs(level, origin, rotation);
            case HEROBRINE_TOTEM -> before = totem(level, origin);
        }
        player.displayClientMessage(Component.translatable("message.imherobrine.structure_built", type.title(), before), true);
    }

    public static int importStructure(ServerPlayer player, String name) {
        return importStructure(player, name, 0);
    }

    public static int importStructure(ServerPlayer player, String name, int rotation) {
        if (!name.matches("[a-zA-Z0-9_-]{1,48}")) {
            player.displayClientMessage(Component.translatable("message.imherobrine.invalid_structure_name"), false);
            return 0;
        }
        Path folder = player.getServer().getServerDirectory().resolve("config").resolve("imherobrine").resolve("structures").normalize();
        Path file = null;
        for (String extension : List.of(".nbt", ".schem", ".litematic")) {
            Path candidate = folder.resolve(name + extension).normalize();
            if (candidate.startsWith(folder) && Files.isRegularFile(candidate)) {
                file = candidate;
                break;
            }
        }
        try {
            if (file == null || Files.size(file) > MAX_SCHEMATIC_BYTES) {
                player.displayClientMessage(Component.translatable("message.imherobrine.structure_file_invalid"), false);
                return 0;
            }
            CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.create(MAX_SCHEMATIC_BYTES * 4));
            String extension = file.getFileName().toString().substring(file.getFileName().toString().lastIndexOf('.'));
            List<ImportedBlock> blocks = switch (extension) {
                case ".nbt" -> readVanillaStructure(root);
                case ".schem" -> readSpongeSchematic(root);
                case ".litematic" -> readLitematic(root);
                default -> List.of();
            };
            if (blocks.isEmpty() || blocks.size() > MAX_BLOCKS) {
                player.displayClientMessage(Component.translatable("message.imherobrine.structure_file_invalid"), false);
                return 0;
            }
            HitResult hit = player.pick(70, 0, false);
            BlockPos origin = hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                    ? blockHit.getBlockPos().relative(blockHit.getDirection()) : player.blockPosition().relative(player.getDirection(), 5);
            ServerLevel level = (ServerLevel) player.level();
            int minX = blocks.stream().mapToInt(block -> rotateOffset(block.x(), block.z(), rotation).x()).min().orElse(0);
            int minZ = blocks.stream().mapToInt(block -> rotateOffset(block.x(), block.z(), rotation).z()).min().orElse(0);
            int placed = 0;
            for (ImportedBlock block : blocks) {
                HorizontalOffset offset = rotateOffset(block.x(), block.z(), rotation);
                BlockState state = block.state();
                for (int turn = 0; turn < Math.floorMod(rotation, 4); turn++) state = state.rotate(Rotation.CLOCKWISE_90);
                if (isAllowedImportedState(state)
                        && put(level, origin.offset(offset.x() - minX, block.y(), offset.z() - minZ), state)) placed++;
            }
            player.displayClientMessage(Component.translatable("message.imherobrine.structure_imported", placed, name), false);
            return placed;
        } catch (Exception exception) {
            player.displayClientMessage(Component.translatable("message.imherobrine.structure_read_error"), false);
            return 0;
        }
    }

    private static List<ImportedBlock> readVanillaStructure(CompoundTag root) {
        ListTag size = root.getListOrEmpty("size");
        ListTag paletteTag = root.getListOrEmpty("palette");
        ListTag blockTags = root.getListOrEmpty("blocks");
        if (size.size() < 3 || paletteTag.isEmpty() || blockTags.size() > MAX_BLOCKS) return List.of();
        int sx = size.getIntOr(0, 0), sy = size.getIntOr(1, 0), sz = size.getIntOr(2, 0);
        if (!validVolume(sx, sy, sz)) return List.of();
        List<BlockState> palette = readVanillaPalette(paletteTag);
        List<ImportedBlock> result = new ArrayList<>();
        for (int i = 0; i < blockTags.size(); i++) {
            CompoundTag entry = blockTags.getCompoundOrEmpty(i);
            ListTag pos = entry.getListOrEmpty("pos");
            int stateIndex = entry.getIntOr("state", -1);
            if (pos.size() < 3 || stateIndex < 0 || stateIndex >= palette.size()) continue;
            int x = pos.getIntOr(0, -1), y = pos.getIntOr(1, -1), z = pos.getIntOr(2, -1);
            if (inBounds(x, y, z, sx, sy, sz)) result.add(new ImportedBlock(x, y, z, palette.get(stateIndex)));
        }
        return result;
    }

    private static List<ImportedBlock> readSpongeSchematic(CompoundTag input) {
        CompoundTag root = input.getCompoundOrEmpty("Schematic");
        if (root.isEmpty()) root = input;
        int sx = readDimension(root, "Width"), sy = readDimension(root, "Height"), sz = readDimension(root, "Length");
        if (!validVolume(sx, sy, sz)) return List.of();
        CompoundTag blockContainer = root.getCompoundOrEmpty("Blocks");
        CompoundTag paletteTag = blockContainer.isEmpty()
                ? root.getCompoundOrEmpty("Palette") : blockContainer.getCompoundOrEmpty("Palette");
        byte[] data = blockContainer.isEmpty()
                ? root.getByteArray("BlockData").orElse(new byte[0])
                : blockContainer.getByteArray("Data").orElseGet(() -> blockContainer.getByteArray("BlockData").orElse(new byte[0]));
        if (paletteTag.isEmpty() || data.length == 0) return List.of();
        Map<Integer, BlockState> palette = new HashMap<>();
        for (String key : paletteTag.keySet()) {
            int id = paletteTag.getIntOr(key, -1);
            BlockState state = parseState(key, null);
            if (id >= 0 && state != null) palette.put(id, state);
        }
        List<ImportedBlock> result = new ArrayList<>();
        int[] cursor = {0};
        int volume = sx * sy * sz;
        for (int index = 0; index < volume; index++) {
            int paletteIndex = readVarInt(data, cursor);
            if (paletteIndex < 0) return List.of();
            BlockState state = palette.get(paletteIndex);
            if (state == null || state.isAir()) continue;
            int x = index % sx;
            int z = index / sx % sz;
            int y = index / (sx * sz);
            result.add(new ImportedBlock(x, y, z, state));
        }
        return result;
    }

    private static List<ImportedBlock> readLitematic(CompoundTag root) {
        CompoundTag regions = root.getCompoundOrEmpty("Regions");
        List<ImportedBlock> absolute = new ArrayList<>();
        int scannedBlocks = 0;
        for (String name : regions.keySet()) {
            CompoundTag region = regions.getCompoundOrEmpty(name);
            CompoundTag sizeTag = region.getCompoundOrEmpty("Size");
            CompoundTag position = region.getCompoundOrEmpty("Position");
            int rawX = sizeTag.getIntOr("x", 0), rawY = sizeTag.getIntOr("y", 0), rawZ = sizeTag.getIntOr("z", 0);
            int sx = Math.abs(rawX), sy = Math.abs(rawY), sz = Math.abs(rawZ);
            if (!validVolume(sx, sy, sz)) continue;
            scannedBlocks += sx * sy * sz;
            if (scannedBlocks > MAX_BLOCKS) return List.of();
            ListTag paletteTag = region.getListOrEmpty("BlockStatePalette");
            long[] packed = region.getLongArray("BlockStates").orElse(new long[0]);
            if (paletteTag.isEmpty() || packed.length == 0) continue;
            List<BlockState> palette = readVanillaPalette(paletteTag);
            if (palette.isEmpty()) continue;
            int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(palette.size() - 1));
            long mask = (1L << bits) - 1L;
            int baseX = position.getIntOr("x", 0) + Math.min(0, rawX + 1);
            int baseY = position.getIntOr("y", 0) + Math.min(0, rawY + 1);
            int baseZ = position.getIntOr("z", 0) + Math.min(0, rawZ + 1);
            int volume = sx * sy * sz;
            for (int index = 0; index < volume && absolute.size() <= MAX_BLOCKS; index++) {
                long bitIndex = (long) index * bits;
                int longIndex = (int) (bitIndex >>> 6);
                int bitOffset = (int) (bitIndex & 63);
                if (longIndex >= packed.length) break;
                long value = packed[longIndex] >>> bitOffset;
                if (bitOffset + bits > 64 && longIndex + 1 < packed.length) value |= packed[longIndex + 1] << (64 - bitOffset);
                int paletteIndex = (int) (value & mask);
                if (paletteIndex >= palette.size()) continue;
                BlockState state = palette.get(paletteIndex);
                if (state.isAir()) continue;
                int x = index % sx, z = index / sx % sz, y = index / (sx * sz);
                absolute.add(new ImportedBlock(baseX + (rawX < 0 ? sx - 1 - x : x),
                        baseY + (rawY < 0 ? sy - 1 - y : y), baseZ + (rawZ < 0 ? sz - 1 - z : z), state));
            }
        }
        if (absolute.isEmpty() || absolute.size() > MAX_BLOCKS) return List.of();
        int minX = absolute.stream().mapToInt(ImportedBlock::x).min().orElse(0);
        int minY = absolute.stream().mapToInt(ImportedBlock::y).min().orElse(0);
        int minZ = absolute.stream().mapToInt(ImportedBlock::z).min().orElse(0);
        return absolute.stream().map(block -> new ImportedBlock(block.x() - minX, block.y() - minY,
                block.z() - minZ, block.state())).toList();
    }

    private static List<BlockState> readVanillaPalette(ListTag entries) {
        List<BlockState> states = new ArrayList<>(entries.size());
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompoundOrEmpty(i);
            BlockState state = parseState(entry.getStringOr("Name", ""), entry.getCompoundOrEmpty("Properties"));
            states.add(state == null ? Blocks.AIR.defaultBlockState() : state);
        }
        return states;
    }

    private static BlockState parseState(String name, CompoundTag properties) {
        Map<String, String> values = new HashMap<>();
        int open = name.indexOf('[');
        String blockName = open >= 0 ? name.substring(0, open) : name;
        if (open >= 0 && name.endsWith("]")) {
            for (String pair : name.substring(open + 1, name.length() - 1).split(",")) {
                int equals = pair.indexOf('=');
                if (equals > 0 && equals < pair.length() - 1) values.put(pair.substring(0, equals), pair.substring(equals + 1));
            }
        }
        if (properties != null) {
            for (String key : properties.keySet()) values.put(key, properties.getStringOr(key, ""));
        }
        ResourceLocation id = ResourceLocation.tryParse(blockName);
        if (id == null) return null;
        Block block = BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
        if (block == null) return null;
        BlockState state = block.defaultBlockState();
        for (Property<?> property : block.getStateDefinition().getProperties()) {
            String value = values.get(property.getName());
            if (value != null && !value.isEmpty()) state = setProperty(state, property, value);
        }
        return state;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static BlockState setProperty(BlockState state, Property property, String value) {
        var parsed = property.getValue(value);
        return parsed.isPresent() ? state.setValue(property, (Comparable) parsed.get()) : state;
    }

    private static boolean validVolume(int sx, int sy, int sz) {
        return sx > 0 && sy > 0 && sz > 0 && (long) sx * sy * sz <= MAX_BLOCKS;
    }

    private static int readDimension(CompoundTag tag, String key) {
        return tag.getInt(key).orElseGet(() -> tag.getShort(key).map(Short::intValue).orElse(0));
    }

    private static boolean inBounds(int x, int y, int z, int sx, int sy, int sz) {
        return x >= 0 && x < sx && y >= 0 && y < sy && z >= 0 && z < sz;
    }

    private static boolean isAllowedImportedState(BlockState state) {
        return !state.isAir() && state.getBlock() != Blocks.BEDROCK && state.getBlock() != Blocks.COMMAND_BLOCK;
    }

    private static int readVarInt(byte[] data, int[] cursor) {
        int result = 0;
        int shift = 0;
        while (cursor[0] < data.length && shift < 35) {
            int value = data[cursor[0]++] & 0xFF;
            result |= (value & 0x7F) << shift;
            if ((value & 0x80) == 0) return result;
            shift += 7;
        }
        return -1;
    }

    private static int pyramid(ServerLevel level, BlockPos origin, Block block, int width) {
        int count = 0;
        for (int layer = 0; layer < (width + 1) / 2; layer++) {
            int half = width / 2 - layer;
            for (int x = -half; x <= half; x++) {
                for (int z = -half; z <= half; z++) {
                    if (put(level, origin.offset(x, layer, z), block.defaultBlockState())) count++;
                }
            }
        }
        return count;
    }

    private static int pixelText(ServerLevel level, BlockPos origin, String text, int rotation) {
        BlockState block = Blocks.GLOWSTONE.defaultBlockState();
        int count = 0;
        int offset = 0;
        for (char ch : text.toUpperCase().toCharArray()) {
            String[] rows = glyph(ch);
            if (rows == null) { offset += 6; continue; }
            for (int y = 0; y < rows.length; y++) {
                for (int x = 0; x < rows[y].length(); x++) {
                    if (rows[y].charAt(x) != '1') continue;
                    BlockPos pos = rotate(origin, offset + x, 6 - y, rotation);
                    if (put(level, pos, block)) count++;
                }
            }
            offset += 6;
            if (offset > 100) break;
        }
        return count;
    }

    public static String[] glyph(char character) {
        return switch (Character.toUpperCase(character)) {
            case 'H' -> new String[]{"10001", "10001", "10001", "11111", "10001", "10001", "10001"};
            case 'E' -> new String[]{"11111", "10000", "10000", "11110", "10000", "10000", "11111"};
            case 'R' -> new String[]{"11110", "10001", "10001", "11110", "10100", "10010", "10001"};
            case 'O' -> new String[]{"01110", "10001", "10001", "10001", "10001", "10001", "01110"};
            case 'B' -> new String[]{"11110", "10001", "10001", "11110", "10001", "10001", "11110"};
            case 'I' -> new String[]{"11111", "00100", "00100", "00100", "00100", "00100", "11111"};
            case 'N' -> new String[]{"10001", "11001", "11001", "10101", "10011", "10011", "10001"};
            case 'S' -> new String[]{"01111", "10000", "10000", "01110", "00001", "00001", "11110"};
            case 'T' -> new String[]{"11111", "00100", "00100", "00100", "00100", "00100", "00100"};
            case 'P' -> new String[]{"11110", "10001", "10001", "11110", "10000", "10000", "10000"};
            default -> null;
        };
    }

    private static int tunnel(ServerLevel level, BlockPos origin, int rotation) {
        int count = 0;
        for (int length = 0; length < 16; length++) {
            for (int y = -1; y <= 2; y++) {
                for (int side = -1; side <= 2; side++) {
                    BlockPos pos = rotate(origin, length, y, side, rotation);
                    boolean frame = y == -1 || y == 2 || side == -1 || side == 2;
                    if (frame && put(level, pos, Blocks.COBBLESTONE.defaultBlockState())) count++;
                    else if (!frame && put(level, pos, Blocks.AIR.defaultBlockState())) count++;
                }
            }
            if (length % 4 == 1) {
                BlockPos torchPos = rotate(origin, length, 1, 0, rotation);
                Direction inward = switch (Math.floorMod(rotation, 4)) {
                    case 1 -> Direction.WEST;
                    case 2 -> Direction.NORTH;
                    case 3 -> Direction.EAST;
                    default -> Direction.SOUTH;
                };
                BlockState torch = Blocks.REDSTONE_WALL_TORCH.defaultBlockState().setValue(net.minecraft.world.level.block.RedstoneWallTorchBlock.FACING, inward);
                if (torch.canSurvive(level, torchPos) && put(level, torchPos, torch)) count++;
            }
        }
        return count;
    }

    private static int signs(ServerLevel level, BlockPos origin, int rotation) {
        List<Component> lines = List.of(
                Component.translatable("sign.imherobrine.see_you"),
                Component.translatable("sign.imherobrine.do_not_turn"),
                Component.translatable("sign.imherobrine.he_is_here"));
        int count = 0;
        for (int i = 0; i < lines.size(); i++) {
            BlockPos pos = rotate(origin, i * 2, 0, 0, rotation);
            if (!level.hasChunkAt(pos)) continue;
            BlockState state = Blocks.OAK_SIGN.defaultBlockState();
            if (!put(level, pos, state)) continue;
            count++;
            if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
                var text = sign.getFrontText();
                for (int line = 0; line < 4; line++) text = text.setMessage(line, line == 1 ? lines.get(i) : Component.literal(""));
                sign.setText(text, true);
            }
        }
        return count;
    }

    private static int totem(ServerLevel level, BlockPos origin) {
        int count = 0;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            if (put(level, origin.offset(x, 0, z), x == 0 && z == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.GOLD_BLOCK.defaultBlockState())) count++;
        }
        BlockPos top = origin.above();
        if (put(level, top, Blocks.NETHERRACK.defaultBlockState())) count++;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos torch = top.relative(side);
            BlockState torchState = Blocks.REDSTONE_WALL_TORCH.defaultBlockState().setValue(net.minecraft.world.level.block.RedstoneWallTorchBlock.FACING, side);
            if (put(level, torch, torchState)) count++;
        }
        if (put(level, top.above(), Blocks.FIRE.defaultBlockState())) count++;
        return count;
    }

    private static BlockPos rotate(BlockPos origin, int forward, int up, int side, int rotation) {
        HorizontalOffset offset = rotateOffset(forward, side, rotation);
        return origin.offset(offset.x(), up, offset.z());
    }

    public static HorizontalOffset rotateOffset(int forward, int side, int rotation) {
        return switch (Math.floorMod(rotation, 4)) {
            case 1 -> new HorizontalOffset(-side, forward);
            case 2 -> new HorizontalOffset(-forward, -side);
            case 3 -> new HorizontalOffset(side, -forward);
            default -> new HorizontalOffset(forward, side);
        };
    }

    private static BlockPos rotate(BlockPos origin, int forward, int up, int rotation) {
        return rotate(origin, forward, up, 0, rotation);
    }

    private static boolean put(ServerLevel level, BlockPos pos, BlockState state) {
        if (!level.hasChunkAt(pos) || pos.getY() <= level.getMinY() || pos.getY() >= level.getMaxY() || !state.canSurvive(level, pos)) return false;
        level.setBlock(pos, state, 3);
        return true;
    }
}
