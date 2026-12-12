package com.kyawzinlinn.sonora.playback;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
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
public final class Media3PlaybackController_Factory implements Factory<Media3PlaybackController> {
  private final Provider<Context> contextProvider;

  private Media3PlaybackController_Factory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public Media3PlaybackController get() {
    return newInstance(contextProvider.get());
  }

  public static Media3PlaybackController_Factory create(Provider<Context> contextProvider) {
    return new Media3PlaybackController_Factory(contextProvider);
  }

  public static Media3PlaybackController newInstance(Context context) {
    return new Media3PlaybackController(context);
  }
}
