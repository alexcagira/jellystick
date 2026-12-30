## Jellystick: what's new compared to Jellyfin for Android TV

A fork of [jellyfin-androidtv](https://github.com/jellyfin/jellyfin-androidtv) built for the Fire TV Stick 4K Max.
Every new feature can be turned off in *Settings → Customization → Home* to get the classic interface back.

### Home
- Streaming-style home screen: floating glass navigation bar, media bar with title logos and a blurred background of the current slide.
- Rows: **Continue Watching** (in progress and next episodes, sorted by recent activity; it changes instantly when you leave a video, without waiting for the server, also on the movie and TV show pages), **Watchlist**, **Trending this week** ranked 1 to 10: what is **trending on TMDB this week** (with your free TMDB key, in Settings → Customization → Home) and then **on IMDb** (votes gained beyond the usual, from IMDb's official data file), with the most watched on your server for the empty spots; hidden libraries and copies of the same title don't count, **Latest Episodes** (by air date, not by date added), **Latest Films**, **Recently added** and **Favourites**. Latest Episodes, Latest Films and the recently added rows end with a **Show more** card: the whole list in Browse, by release or by date added, only with the libraries shown on the device (hidden ones stay out).
- Poster badges: resolution (4K, 1080p…), **Dolby Vision**, **Atmos / TrueHD / Digital**, **HDR10+ / HDR / HLG** and **flags for the audio languages** (Latin American Spanish with the Mexican flag, Brazilian Portuguese…).
- Red *New episode / New season / New series* labels only for what **aired** in the last 14 days (an old season you just added gets no label).
- No duplicates when a title is in several libraries (e.g. one per language).
- Configurable section order. Libraries in the bar: move, hide, browse and scan (admin) with a long press on OK.
- Instant start: shows what it showed last time and refreshes in the background.
- New titles on the server show up by themselves on the home screen, library pages and details pages as soon as the server announces them (sooner for administrators).
- **IMDb stars** on posters, the media bar, details pages and the pause screen (from IMDb's official dataset, updated every week).

### Movie and TV show libraries
- Each library gets its own page, like the home screen: media bar, pills with the other libraries of the same kind, **Collections** and **Browse**.
- Rows: the library's Continue Watching, the library's **Trending this week** (TMDB and IMDb), Latest Films / Latest Episodes (by air date; 16:9 with quality and flags), Recently added, *Because you watched… / liked… / have … in your Watchlist*, IMDb Top 250, collections, studios and networks, genres with their own titles, tags and **seasonal rows** (Halloween, Christmas, Valentine's Day, summer). Long rows end with **See all**; Latest Films, Latest Episodes and Recently added with **Show more**: the whole list in Browse, in the same order (by release or by date added), page by page so it opens at once.
- Loads in steps and is cached on the device, so it shows up right away.
- **Browse**: paged grid with an **A–Z** jump bar, filters (unwatched, watched, favourites), genres merged across languages (Action/Acción), Spanish age ratings, **audio language**, sorting, shuffle and tags.
- An **IMDb Top 250** collection with your movies, synced every week.
- **Audio language collections** (with a flag poster) that update themselves every day.
- **Series collections by streaming service** (Netflix, HBO Max, Prime Video, Disney+, Apple TV+…) or TV network, also kept up to date. The *Collections* pill of TV show libraries only lists series collections, and the one of film libraries leaves them out.

### Details pages
- New pages for movies, series, seasons and people: full-screen backdrop with logo, rating, genres and overview; Next up, seasons, episode carousel, cast and similar titles. They open at once and the slowest part (*More like this*) comes after.
- **IMDb** rating and, for movies, the **Letterboxd** average (0 to 5).
- **Play / Resume S01:E05 / Resume from 1:05:32** button with **⏮** next to it to start from the beginning, favourite, trailer, watched, file info and **Watchlist** (synced with the KefinTweaks watchlist on the web).
- Switch seasons without leaving the page (on long series the season pills scroll to the current season by themselves and follow the cursor), ✓ to mark episodes as watched, and **quality and flags on every episode**.
- **Series theme song** with fade in and out.
- Poster menu (long press on OK): play, watched/unwatched, **add to watchlist**, more info, go to the series or season, file info and **Identify**, like on the web (admin).

### Player
- New controls: a clean screen while playing, seeking with thumbnails (the video only jumps when you press **OK**; otherwise it keeps playing where it was), chapters on the bar, "Ends at…" and a *You're watching* pause screen.
- **Capsules under the title**, like Plex: the video (*4K DoVi/HDR10+ HEVC Main 10*), the audio playing (*English EAC3 5.1 + Atmos*) and the subtitles (*English SRT*); they change when you pick another track.
- **Buttons above the seek bar** (↑ from the bar reaches them, starting with the last one used) and **small menus in the corner**, right above their button, so the film stays in view: audio ("English (EAC3 5.1 + Atmos)" with the track title underneath), subtitles ("English (SRT)", with CC / forced / separate file), quality, playback mode, speed, subtitle offset and Anime4K. ↓ on the last option or **Back** close the menu and go back to the button; Back never closes the film or episode from a menu.
- **Scenes under the seek bar**: no button; ↓ from the bar shows their thumbnails while the film keeps playing, OK jumps to the scene and ↑ goes back to the bar. The thumbnails come from the trickplay images (with the server's scene image on top, when there is one) and load when the film or episode starts, so they are ready when you open them.
- **Subtitles move up** above the seek bar while the controls show and go back down when they hide.
- Menus for audio, subtitles, quality, speed, **subtitle offset** and **playback mode**.
- **The audio and subtitles you pick are remembered**: a movie's for that movie and an episode's for **every episode of the series** (*None* too). Each file gets the track that looks the same: same language (jpn/ja, fre/fra… count as one) and then the same name (*Signs & Songs* versus *Full*, commentary, SDH), forced flag, codec and channels. If an episode doesn't have that language, the usual default is used.
- **Subtitles your way** with a preview: one-press styles (Netflix-like, classic, bold, box, yellow), outline or shadow, font, size, weight and colours.
- **☰ in the player: stream info** in a glass panel on the right: direct play, remux or transcoding and why, the file, the original and sent video and audio, the Fire TV decoders, subtitles (and whether the server burns them in), dropped frames and buffer. Updated every second without stopping the video.
- Fixed: some episodes of long series (South Park) **did nothing** when played from *Continue Watching* or the details page; when the server's episode list leaves them out, the app reads them from the series folder.
- **Skip intro / credits / recap** with Jellyfin media segments or Intro Skipper.
- When a file fails in direct play, the app automatically retries with **Dolby Vision as HDR10, converted audio or transcoding** from the same position, and remembers it for the whole series.
- **Dolby Vision + HDR10+ played directly, as Dolby Vision** on the Fire TV 4K / 4K Max (e.g. *The Rings of Power*), like Plex: the server used to remove Dolby Vision (remux) and the TV showed HDR. The app hides the HDR10+ metadata from the Dolby Vision decoder, which is what made the screen black. Atmos audio goes through as passthrough.
- **Anime4K** for anime, like in Jelly5: a ✦ button in the controls with **Sharp upscaler (fast)**, **Sharp + darker lines**, **Restore + upscale CNN S (light)** and **Mode A** (the one of Anime4K's mpv templates: restore and upscale with the M networks, the most visible), up to 1080p. The networks compute in half precision (fp16), almost twice as fast on the Fire TV's GPU. It applies at once and is kept for the whole series (everything else starts without it). SDR video only; when the Fire TV can't keep up it moves to a lighter mode by itself, and if its GPU can't do it, it turns off with a message.
- **Anime4K in 4K (experimental)**: in the same menu, *4K (experimental): 1080p to 4K* draws at the TV's resolution, so 1080p anime goes through Anime4K's x2 upscale too. *Test 4K* shows a pattern of 1 and 2 pixel lines for 20 s to see whether the TV really gets 4K or the Fire TV reduces it to 1080p. When 4K can't keep up, it goes back to 1080p by itself.
- **4K HLG (and HDR) that looked like marble**, with blotches and contour lines: video is only decoded by the Fire TV's chip now. When the chip's decoder didn't start (or with *Prefer FFmpeg*), a software decoder that can't handle 10-bit took over; now, if the chip can't, the server converts it.
- Two more options in *Playback mode* (⇄) for those cases: **HLG to SDR** (or HDR10 / Dolby Vision to SDR: converted by the server, at the chosen quality) and **Repackage (remux) at original quality** (the file's video as it is even over the player's quality limit). Both are kept for the whole series.
- **AV1 that the Fire TV shows with broken blocks** (green and pink areas, smears that drag on until the next key frame; fine on a phone or a computer): in ⇄, **AV1 to HEVC (converted by the server)**. Only the video changes: same size (4K), HDR10 when the server keeps it and the chosen quality; kept for the whole series. When HEVC encoding is off on the server it sends H.264, and the app says where to turn it on.
- Fire TV options: **play Dolby Vision as HDR10** (no blocks of earlier frames: the Dolby Vision metadata is removed before decoding), and *audio offload* can be turned off (avoids frozen video with Atmos).

### Live TV
- **Live TV page** with the tabs **Programmes**, **Guide**, **Channels** and **Favourites** (like Jellyfin web), glass navigation bar and blurred background.
- **Programmes** (the first tab): a **media bar with the highlights of the guide** like the home one (matches and other sports live or about to start, films, premieres) with the channel logo and a *LIVE* tag, and the rows of the web: **On now**, **Shows**, **Movies**, **Sports**, **For kids** and **News**, with the time (*20:00 – 21:00* or *Sun 22 Nov 10:30*), the episode and the channel. Programmes without a picture show the whole channel logo.
- **Channels**: every channel in a grid (logo, number, name, what's on, until when and how far it is) with a **channel search** and an **All / Favourites** filter on the side. Holding OK on a channel **adds it to the favourites** or takes it out.
- **Favourites**: your favourite channels with the picture of what they show now.
- **Guide**: it asks for the programmes (EPG) with the server's time. With *No program data available* on every channel, the app asked for the hours of the Fire TV's clock, and when its time or time zone don't match the server's it asked for hours without programmes. Now it asks for the server's hours and places the programmes on the Fire TV's clock (a message says when they don't match). Each programme is also read on its own and the channels are asked for in small groups and with more time; if the guide is still empty, a message says what came. Same in the guide of the player.
- Fixed: **channels kept loading** after opening the Live TV page. The guide's pictures, which the server downloads from the EPG and can be slow, took up the queue of connections of the video: now pictures have their own queue, the page asks for the rows two at a time and only for the next 12 hours, and it stops loading as soon as a channel is tuned in.
- **Programme page**: its picture as background, the channel logo, times, time left, **Watch now**, **Record** / **Record series** and what the channel shows next.
- **Modern player for live TV too**: channel logo, the programme with *LIVE*, the bar of the programme from its start to its end, *Ends at…*; ↓ opens the channels and buttons the guide and the stream info. **☰ no longer opens the guide**: like with films and series, it shows the stream info.
- Fixed: after opening the guide or the channel changer and closing them without changing the channel, OK didn't bring back the controls and the timeline.
- The guide and the channel changer in the colours and fonts of the rest of the app: dark rounded cards, white when focused.

### Music
- New music page: media bar with recommendations (*Because you listen to…*), **stations** by artist and genre, configurable rows and quick links.
- Album, playlist, artist and genre pages with a **heart on every song** and an automatic **Favourite Tracks** playlist.
- **Hold OK on an album** of the music page (or of an artist): *Play*, *Shuffle*, *Radio*, *Go to artist* and *Add to queue*. On a song: *Play*, *Add to queue*, *Add to favourites*, *Go to album* and *Go to artist*; on a playlist, *Play*, *Shuffle*, *Radio* and *Add to queue*. It doesn't depend on the shared queue.
- **⏩ / ⏪ twice quickly** while a song plays, on any screen: next / previous song of the queue or album (once: 10 seconds forward or back). When the queue started at that song, ⏪⏪ plays the one before it in the queue. It also works when the Fire TV sends the remote's keys straight to the music session.
- **Artist stations with their songs**: the *Ariana Grande* station (or an album's) plays one song of the artist out of every three, starting with one, mixed with the rest; before there often was none.
- Redesigned **Now Playing**: optional lyrics, ⏪/⏩ on the remote change songs (pressing twice quickly changes only one), the next cover is already loaded, and a **screensaver** with lyrics and a **Next up** card (cover, song and album of the next one) in the last 10 seconds. The progress bar follows the real position every second (it could reach the end before the song in the screensaver).
- The **☰ button** on the remote stops the music from any screen (like *Stop*); in the video player it opens the stream info.
- A *now playing* bubble in the navigation bar.
- **Shared queue**: a QR code lets anyone on your Wi-Fi search your library and add songs or albums from their phone. When the queue ends, what played is kept: a new song starts from itself and the earlier ones stay in the queue to play again, until you press ☰.
- Fixes: the queue no longer stops after 5 or 6 songs, and the Fire TV doesn't go to sleep while music is playing.

### Search
- New search with **voice**, results in sections (Films, Series, Collections, Episodes, People and Music) and posters with every badge.
- Without text: genres as colour tiles and popular tags; music-only search with music genres.

### Fire TV
- Its own **Jellystick** app (`com.jellystick.tv`) with a green name, logo (its own rhombus) and banner: installs next to the official app. On the Fire TV home screen the logo sits on the grey of the tile, like other apps. The server dashboard shows it as *Jellystick*.
- The player opens sooner and goes first: pressing play pauses whatever else was loading, and the next episodes of the queue are loaded once it plays.
- **App language** in Settings (under Subtitles): the TV's or any of Jellyfin's translations. Jellystick's new screens are in English and Spanish.
- **Update from Settings**: downloads and installs the latest version published on GitHub. The app version is the release's (v1.2.2, v1.2.3…).
- Optimized release build (R8 + baseline profile), smooth scrolling between rows, and focus returns to where you were.
