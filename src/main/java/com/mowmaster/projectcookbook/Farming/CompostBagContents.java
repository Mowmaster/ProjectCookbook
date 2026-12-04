package com.mowmaster.projectcookbook.Farming;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Item component (projectcookbook:compost_bag): the compost in a compost bag, as stacks of each kind (CompostContents)
 * in the order they went in. It's used last in, first out.
 */
public record CompostBagContents(List<Entry> entries) {
    public static final CompostBagContents EMPTY = new CompostBagContents(List.of());

    public record Entry(CompostContents contents, int count) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                CompostContents.CODEC.fieldOf("compost").forGetter(Entry::contents),
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("count").forGetter(Entry::count)
        ).apply(instance, Entry::new));
        public static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                CompostContents.STREAM_CODEC, Entry::contents,
                ByteBufCodecs.VAR_INT, Entry::count,
                Entry::new);
    }

    public static final Codec<CompostBagContents> CODEC = Entry.CODEC.listOf().xmap(CompostBagContents::new, CompostBagContents::entries);
    public static final StreamCodec<ByteBuf, CompostBagContents> STREAM_CODEC = Entry.STREAM_CODEC.apply(ByteBufCodecs.list()).map(CompostBagContents::new, CompostBagContents::entries);

    public CompostBagContents {
        entries = List.copyOf(entries);
    }

    public int total() {
        int total = 0;
        for (Entry entry : entries) total += entry.count();
        return total;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    /** The compost that comes out next (the last kind put in), or null if empty. */
    public @Nullable CompostContents next() {
        return entries.isEmpty() ? null : entries.getLast().contents();
    }

    /** The bag with more of a kind added (onto the last stack if it's the same kind). */
    public CompostBagContents add(CompostContents contents, int count) {
        if (count <= 0) return this;
        List<Entry> list = new ArrayList<>(entries);
        if (!list.isEmpty() && list.getLast().contents().equals(contents)) {
            list.set(list.size() - 1, new Entry(contents, list.getLast().count() + count));
        } else {
            list.add(new Entry(contents, count));
        }
        return new CompostBagContents(list);
    }

    /** The bag with up to this many of the next kind taken out. */
    public CompostBagContents remove(int count) {
        if (entries.isEmpty() || count <= 0) return this;
        List<Entry> list = new ArrayList<>(entries);
        Entry last = list.getLast();
        if (last.count() > count) list.set(list.size() - 1, new Entry(last.contents(), last.count() - count));
        else list.removeLast();
        return new CompostBagContents(list);
    }

    /** How many of the next kind there are (in one stack). */
    public int nextCount() {
        return entries.isEmpty() ? 0 : entries.getLast().count();
    }
}
