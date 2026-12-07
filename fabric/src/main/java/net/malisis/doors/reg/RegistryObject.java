package net.malisis.doors.reg;

import java.util.function.Supplier;

public final class RegistryObject<T> implements Supplier<T> {
    private final Supplier<? extends T> factory;
    private T value;
    private final net.minecraft.resources.ResourceLocation id;
    public net.minecraft.resources.ResourceLocation getId() { return id; }
    RegistryObject(net.minecraft.resources.ResourceLocation id, Supplier<? extends T> f) { this.id = id; factory = f; }
    T create() { return value = factory.get(); }
    @Override public T get() {
        if (value == null) throw new IllegalStateException("Objet pas encore enregistré");
        return value;
    }
}
