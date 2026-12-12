package com.kyawzinlinn.sonora.playback;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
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
public final class AudioSessionHolder_Factory implements Factory<AudioSessionHolder> {
  @Override
  public AudioSessionHolder get() {
    return newInstance();
  }

  public static AudioSessionHolder_Factory create() {
    return InstanceHolder.INSTANCE;
  }

  public static AudioSessionHolder newInstance() {
    return new AudioSessionHolder();
  }

  private static final class InstanceHolder {
    static final AudioSessionHolder_Factory INSTANCE = new AudioSessionHolder_Factory();
  }
}
