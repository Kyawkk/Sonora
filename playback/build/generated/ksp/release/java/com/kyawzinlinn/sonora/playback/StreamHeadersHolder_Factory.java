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
public final class StreamHeadersHolder_Factory implements Factory<StreamHeadersHolder> {
  @Override
  public StreamHeadersHolder get() {
    return newInstance();
  }

  public static StreamHeadersHolder_Factory create() {
    return InstanceHolder.INSTANCE;
  }

  public static StreamHeadersHolder newInstance() {
    return new StreamHeadersHolder();
  }

  private static final class InstanceHolder {
    static final StreamHeadersHolder_Factory INSTANCE = new StreamHeadersHolder_Factory();
  }
}
