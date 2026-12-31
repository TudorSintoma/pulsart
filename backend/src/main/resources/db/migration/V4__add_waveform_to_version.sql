-- The loudness of each part of an audio file, from 0 to 100, for drawing its wave.
-- Empty for video and artwork, and when the browser could not read the audio.
alter table version
    add column waveform int[] check (cardinality(waveform) <= 1000);
