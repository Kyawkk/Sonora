package com.kyawzinlinn.sonora.playback.service;

import com.kyawzinlinn.sonora.playback.AudioSessionHolder;
import com.kyawzinlinn.sonora.playback.MediaLibraryBrowseProvider;
import com.kyawzinlinn.sonora.playback.StreamHeadersHolder;
import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import javax.annotation.processing.Generated;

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
public final class SonoraPlaybackService_MembersInjector implements MembersInjector<SonoraPlaybackService> {
  private final Provider<AudioSessionHolder> audioSessionHolderProvider;

  private final Provider<StreamHeadersHolder> streamHeadersHolderProvider;

  private final Provider<MediaLibraryBrowseProvider> browseProvider;

  private SonoraPlaybackService_MembersInjector(
      Provider<AudioSessionHolder> audioSessionHolderProvider,
      Provider<StreamHeadersHolder> streamHeadersHolderProvider,
      Provider<MediaLibraryBrowseProvider> browseProvider) {
    this.audioSessionHolderProvider = audioSessionHolderProvider;
    this.streamHeadersHolderProvider = streamHeadersHolderProvider;
    this.browseProvider = browseProvider;
  }

  @Override
  public void injectMembers(SonoraPlaybackService instance) {
    injectAudioSessionHolder(instance, audioSessionHolderProvider.get());
    injectStreamHeadersHolder(instance, streamHeadersHolderProvider.get());
    injectBrowseProvider(instance, browseProvider.get());
  }

  public static MembersInjector<SonoraPlaybackService> create(
      Provider<AudioSessionHolder> audioSessionHolderProvider,
      Provider<StreamHeadersHolder> streamHeadersHolderProvider,
      Provider<MediaLibraryBrowseProvider> browseProvider) {
    return new SonoraPlaybackService_MembersInjector(audioSessionHolderProvider, streamHeadersHolderProvider, browseProvider);
  }

  @InjectedFieldSignature("com.kyawzinlinn.sonora.playback.service.SonoraPlaybackService.audioSessionHolder")
  public static void injectAudioSessionHolder(SonoraPlaybackService instance,
      AudioSessionHolder audioSessionHolder) {
    instance.audioSessionHolder = audioSessionHolder;
  }

  @InjectedFieldSignature("com.kyawzinlinn.sonora.playback.service.SonoraPlaybackService.streamHeadersHolder")
  public static void injectStreamHeadersHolder(SonoraPlaybackService instance,
      StreamHeadersHolder streamHeadersHolder) {
    instance.streamHeadersHolder = streamHeadersHolder;
  }

  @InjectedFieldSignature("com.kyawzinlinn.sonora.playback.service.SonoraPlaybackService.browseProvider")
  public static void injectBrowseProvider(SonoraPlaybackService instance,
      MediaLibraryBrowseProvider browseProvider) {
    instance.browseProvider = browseProvider;
  }
}
