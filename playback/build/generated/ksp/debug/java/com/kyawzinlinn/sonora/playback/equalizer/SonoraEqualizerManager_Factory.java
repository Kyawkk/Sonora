package com.kyawzinlinn.sonora.playback.equalizer;

import com.kyawzinlinn.sonora.playback.AudioSessionHolder;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast",
    "deprecation",
    "nullness:initialization.field.uninitialized"
})
public final class SonoraEqualizerManager_Factory implements Factory<SonoraEqualizerManager> {
  private final Provider<AudioSessionHolder> audioSessionHolderProvider;

  private SonoraEqualizerManager_Factory(Provider<AudioSessionHolder> audioSessionHolderProvider) {
    this.audioSessionHolderProvider = audioSessionHolderProvider;
  }

  @Override
  public SonoraEqualizerManager get() {
    return newInstance(audioSessionHolderProvider.get());
  }

  public static SonoraEqualizerManager_Factory create(
      Provider<AudioSessionHolder> audioSessionHolderProvider) {
    return new SonoraEqualizerManager_Factory(audioSessionHolderProvider);
  }

  public static SonoraEqualizerManager newInstance(AudioSessionHolder audioSessionHolder) {
    return new SonoraEqualizerManager(audioSessionHolder);
  }
}
