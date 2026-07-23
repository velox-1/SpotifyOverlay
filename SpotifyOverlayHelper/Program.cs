using System;
using System.IO;
using System.Text.Json;
using System.Threading.Tasks;
using Windows.Media.Control;
using Windows.Storage.Streams;

namespace SpotifyOverlayHelper
{
    class Program
    {
        static async Task Main(string[] args)
        {
            try
            {
                var manager =
                    await GlobalSystemMediaTransportControlsSessionManager.RequestAsync();


                _ = Task.Run(async () =>
                {
                    while (true)
                    {
                        var command = Console.ReadLine();

                        if (command == null)
                            break;


                        var session = manager.GetCurrentSession();

                        if (session == null)
                            continue;


                        switch (command)
                        {
                            case "next":
                                if (session != null)
                                {
                                    await session.TrySkipNextAsync();
                                }
                                break;


                            case "previous":

                                if (session != null)
                                {
                                    await session.TryChangePlaybackPositionAsync(0);

                                    await Task.Delay(150);

                                    await session.TrySkipPreviousAsync();
                                }

                                break;


                            case "restart":
                                if (session != null)
                                {
                                    await session.TryChangePlaybackPositionAsync(
                                        TimeSpan.Zero.Ticks
                                    );
                                }
                                break;


                            case "playpause":
                                if (session != null)
                                {
                                     await session.TryTogglePlayPauseAsync();
                                }
                                break;

                            case "volume_up":
                                SpotifyAudioVolume.Adjust(0.01f);
                                break;

                            case "volume_down":
                                SpotifyAudioVolume.Adjust(-0.01f);
                                break;
                            
                        }
                    }
                });


                while (true)
                {
                    var session =
                        manager.GetCurrentSession();


                    if (session != null)
                    {
                        var mediaProps =
                            await session.TryGetMediaPropertiesAsync();


                        var timeline =
                            session.GetTimelineProperties();


                        var playback =
                            session.GetPlaybackInfo();



                        string thumbnailBase64 = "";


                        if (mediaProps?.Thumbnail != null)
                        {
                            try
                            {
                                using var stream =
                                    await mediaProps.Thumbnail.OpenReadAsync();


                                if (stream.Size > 0)
                                {
                                    using var memory =
                                        new MemoryStream();


                                    await stream
                                        .AsStreamForRead()
                                        .CopyToAsync(memory);


                                    thumbnailBase64 =
                                        Convert.ToBase64String(
                                            memory.ToArray()
                                        );
                                }
                            }
                            catch
                            {
                                thumbnailBase64 = "";
                            }
                        }



                        var response = new
                        {
                            active = true,
                            title = mediaProps?.Title ?? "",
                            artist = mediaProps?.Artist ?? "",
                            album = mediaProps?.AlbumTitle ?? "",
                            status = playback.PlaybackStatus.ToString(),
                            positionMs = (long)timeline.Position.TotalMilliseconds,
                            durationMs = (long)timeline.EndTime.TotalMilliseconds,
                            artwork = thumbnailBase64,
                            volume = SpotifyAudioVolume.Get() ?? 0f
                        };


                        Console.WriteLine(
                            JsonSerializer.Serialize(response)
                        );


                        Console.Out.Flush();
                    }
                    else
                    {
                        Console.WriteLine(
                            JsonSerializer.Serialize(
                                new { active = false }
                            )
                        );

                        Console.Out.Flush();
                    }


                    await Task.Delay(100);
                }

            }
            catch
            {
                Console.WriteLine(
                    JsonSerializer.Serialize(
                        new { active = false }
                    )
                );

                Console.Out.Flush();
            }
        }
    }
}