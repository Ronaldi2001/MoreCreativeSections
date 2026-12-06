/**
 * The public API of More Creative Sections: build sections and groups with {@link me.ronaldi2001.morecreativesections.api.CreativeSection}
 * and {@link me.ronaldi2001.morecreativesections.api.CreativeGroup}, and generate their files with
 * {@link me.ronaldi2001.morecreativesections.api.CreativeSectionProvider} and
 * {@link me.ronaldi2001.morecreativesections.api.CreativeGroupProvider}.
 * <p>
 * Everything in this package is stable: it will not change in a way that breaks a mod built against it except in a new
 * major version. Anything marked {@link org.jetbrains.annotations.ApiStatus.Internal} is in the package only because the
 * rest of the mod has to reach it, and may change at any time. Every other package of this mod ({@code gui},
 * {@code data}, {@code config}, {@code mixin}, {@code platform}) is internal and must not be used.
 */
package me.ronaldi2001.morecreativesections.api;
