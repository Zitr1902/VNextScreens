package dev.vnext.screens;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;

import java.util.function.Supplier;

/**
 * Текстура, пиксели которой мод пишет сам. В 26.4 Minecraft убрал DynamicTexture, а менеджер текстур знает
 * только «поставщиков»: внешнюю текстуру он показывает, но не закрывает — поэтому {@link #release} закрывает её сам.
 */
final class PixelTexture implements TextureHandle {

    private final NativeImage pixels;
    private final GpuTexture texture;
    private final GpuTextureView view;
    private final GpuSampler sampler;
    private Identifier id;

    PixelTexture(Supplier<String> label, int w, int h) {
        pixels = new NativeImage(w, h, false);
        GpuDevice device = RenderSystem.getDevice();
        texture = device.createTexture(label, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, w, h, 1, 1);
        view = device.createTextureView(texture);
        sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST);
    }

    NativeImage pixels() {
        return pixels;
    }

    /** Пиксели — в видеопамять (только поток отрисовки). */
    void upload() {
        pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture);
    }

    void register(Identifier id) {
        this.id = id;
        Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(this, (name, dir) -> { }));
    }

    void release() {
        if (id != null) Minecraft.getInstance().getTextureManager().release(id);
        view.close();
        texture.close();
        pixels.close();
    }

    @Override
    public GpuTextureView textureView() {
        return view;
    }

    @Override
    public GpuSampler sampler() {
        return sampler;
    }
}
