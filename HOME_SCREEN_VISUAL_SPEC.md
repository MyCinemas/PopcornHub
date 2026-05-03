# PopcornHub Home Screen - Visual Specification

## Layout Overview

### Portrait Mode (Mobile)
```
[ POPCORNHUB LOGO ] [Home] [Trending] [Categories] [My List] [Search] [Profile]
===============================================================================
HERO BANNER (Full width, 200dp height)
- Featured movie/show poster
- Gradient overlay
===============================================================================
TRENDING NOW (Section Header + "See All")
[Poster1] [Poster2] [Poster3] [Poster4] [Poster5] -> (Horizontal scroll)
Title    Title    Title    Title    Title
===============================================================================
NEW RELEASES (Section Header + "See All")  
[Poster1] [Poster2] [Poster3] [Poster4] [Poster5] -> (Horizontal scroll)
Title    Title    Title    Title    Title
===============================================================================
CONTINUE WATCHING (Section Header + "See All")
[Poster1] [Poster2] [Poster3] [Poster4] [Poster5] -> (Horizontal scroll)
Title    Title    Title    Title    Title
[Progress] [Progress] [Progress] [Progress] [Progress]
===============================================================================
GENRES: Action, Drama, Comedy, Thriller, Sci-Fi
===============================================================================
BOTTOM NAVIGATION BAR
[Home] [Discovery] [Library] [Referral] [Settings]
```

### Landscape Mode (Tablet/TV)
```
| VERTICAL MENU | MAIN CONTENT AREA
|===============|===============================================
| [Home]         | [ POPCORNHUB LOGO ] [Home] [Trending] [Categories] [My List] [Search] [Profile]
| [Discovery]    | ==============================================================
| [Library]      | HERO BANNER (Full width, 200dp height)
| [Referral]     | - Featured movie/show poster
| [Settings]     | - Gradient overlay
|               | ==============================================================
|               | TRENDING NOW (Section Header + "See All")
|               | [Poster1] [Poster2] [Poster3] [Poster4] [Poster5] [Poster6] -> (Horizontal scroll)
|               | Title    Title    Title    Title    Title    Title
|               | ==============================================================
|               | NEW RELEASES (Section Header + "See All")
|               | [Poster1] [Poster2] [Poster3] [Poster4] [Poster5] [Poster6] -> (Horizontal scroll)
|               | Title    Title    Title    Title    Title    Title
|               | ==============================================================
|               | CONTINUE WATCHING (Section Header + "See All")
|               | [Poster1] [Poster2] [Poster3] [Poster4] [Poster5] [Poster6] -> (Horizontal scroll)
|               | Title    Title    Title    Title    Title    Title
|               | [Progress] [Progress] [Progress] [Progress] [Progress] [Progress]
|               | ==============================================================
|               | v1.0.0 (centered, gray)
```

## Visual Details

### Color Scheme
- **Background**: Solid Black (#000000)
- **Primary Accent**: PopcornHub Orange (#FF7A00)
- **Secondary Text**: Light Gray (#CCCCCC)
- **Inactive Elements**: Dark Gray (#666666)
- **Cards**: Dark Gray (#1A1A1A)

### Typography
- **Section Headers**: 18sp, Bold, PopcornHub Orange
- **Movie Titles**: 14sp, Regular, White
- **Top Bar Items**: 14sp, Bold (selected) / Regular (inactive)
- **Version**: 12sp, Light Gray

### Components

#### Top Bar
- **Logo**: Left aligned, 32dp height
- **Navigation Items**: Home (selected/white), Trending, Categories, My List
- **Icons**: Search, Profile (right aligned, white)

#### Hero Banner
- **Height**: 200dp, full width
- **Content**: Featured movie poster with gradient overlay
- **Card**: Dark gray background, 8dp elevation

#### Content Sections
- **Header Row**: Section title (left, orange) + "See All" (right, orange)
- **Poster Grid**: Horizontal scrolling row
- **Poster Dimensions**: 140dp width × 180dp height
- **Poster Spacing**: 12dp between items
- **Poster Style**: Rounded corners (8dp), elevation (8dp)

#### Continue Watching Progress
- **Progress Bar**: 4dp height, full poster width
- **Colors**: Orange (#FF7A00) for progress, Dark Gray (#303030) for background

#### Bottom Navigation (Portrait)
- **Background**: Dark Gray (#101010)
- **Icons**: Home (selected/orange), Discovery, Library, Referral, Settings
- **Labels**: 10sp text below icons

#### Vertical Menu (Landscape)
- **Width**: 80dp
- **Background**: Dark Gray (#101010)
- **Icons**: Vertically centered, 28dp size
- **Active**: Orange, Inactive: Light Gray

## Visual Flow

1. **User opens app** -> Splash screen (2 seconds) -> Home screen
2. **Hero banner** showcases featured content
3. **Horizontal scrolling** through content categories
4. **Tap poster** -> Navigate to Details screen
5. **Bottom/Vertical navigation** -> Switch between main sections

## Netflix/YouTube Compliance

- **Black background** throughout
- **Orange accent color** for branding
- **Horizontal scrolling** content rows
- **Card-based design** with elevation
- **Responsive layout** for portrait/landscape
- **Clean typography** hierarchy
- **Smooth transitions** between sections

This specification matches the implemented HomeScreen.kt code and provides a complete visual guide for the PopcornHub home interface.
