-- A spot in the picture, in percent: 0,0 is the top left corner and 100,100 the bottom right.
-- Percent and not pixels, because everyone sees the picture in a different size.
alter table comment
    add column pin_x double precision check (pin_x between 0 and 100),
    add column pin_y double precision check (pin_y between 0 and 100),
    -- Half a pin is not a spot
    add check ((pin_x is null) = (pin_y is null));
