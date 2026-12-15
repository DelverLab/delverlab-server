package com.delverlab.server.common.config;

import com.delverlab.server.common.model.ApiEnum;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.core.convert.converter.ConverterFactory;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	@Override
	public void addFormatters(FormatterRegistry registry) {
		registry.addConverterFactory(new StringToApiEnumConverterFactory());
	}

	@SuppressWarnings("rawtypes")
	private static final class StringToApiEnumConverterFactory implements ConverterFactory<String, Enum> {

		@Override
		@SuppressWarnings("unchecked")
		public <T extends Enum> Converter<String, T> getConverter(Class<T> targetType) {
			if (!ApiEnum.class.isAssignableFrom(targetType)) {
				return source -> (T) Enum.valueOf(targetType, source.trim());
			}
			return source -> {
				String normalized = source.trim();
				for (T constant : targetType.getEnumConstants()) {
					if (((ApiEnum) constant).value().equalsIgnoreCase(normalized)
							|| constant.name().equalsIgnoreCase(normalized)) {
						return constant;
					}
				}
				throw new IllegalArgumentException(
						"Invalid value '" + source + "' for " + targetType.getSimpleName());
			};
		}

	}

}
