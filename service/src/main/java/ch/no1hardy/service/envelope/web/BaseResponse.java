package ch.no1hardy.service.envelope.web;

public record BaseResponse<T>(
        T data,
        GlobalData globalData
) {
}
